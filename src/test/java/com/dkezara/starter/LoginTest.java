package com.dkezara.starter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(OutputCaptureExtension.class)
class LoginTest extends ApiTest {

    @Autowired
    private JdbcTemplate database;

    @Test
    void registerLoginAndSeeYourself() throws Exception {
        String name = newName();
        register(name.toUpperCase());
        get("/api/me", tokenFor(name)).andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value(name))
            .andExpect(jsonPath("$.role").value("USER"))
            .andExpect(content().string(not(containsString("asswordHash"))));
    }

    @Test
    void aUsernameCanOnlyBeUsedOnce() throws Exception {
        String name = register(newName());
        post("/api/auth/register", null, credentials(name.toUpperCase(), PASSWORD)).andExpect(status().isConflict());
    }

    @Test
    void nobodyCanRegisterAsAdmin() throws Exception {
        String name = newName();
        post("/api/auth/register", null,
            "{\"username\":\"%s\",\"password\":\"%s\",\"role\":\"ADMIN\"}".formatted(name, PASSWORD))
            .andExpect(status().isBadRequest());
        login(name, PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordAndUnknownUserGiveTheSameAnswer() throws Exception {
        String name = register(newName());
        String wrong = login(name, "wrong-password-1").andExpect(status().isUnauthorized())
            .andReturn().getResponse().getContentAsString();
        String unknown = login("nobody_here", "wrong-password-1").andExpect(status().isUnauthorized())
            .andReturn().getResponse().getContentAsString();
        assertThat(unknown).isEqualTo(wrong);
    }

    @Test
    void theDatabaseHoldsNoReadablePasswordOrToken() throws Exception {
        String name = register(newName());
        String token = tokenFor(name);
        String hash = database.queryForObject(
            "select password_hash from app_users where username = ?", String.class, name);
        assertThat(hash).startsWith("$2").doesNotContain(PASSWORD);
        assertThat(database.queryForList("select hash from login_tokens", String.class))
            .isNotEmpty().doesNotContain(token);
    }

    @Test
    void aRefusedPasswordIsNotRepeatedOrLogged(CapturedOutput output) throws Exception {
        post("/api/auth/register", null, credentials("x", "shortpw99"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fields.username").exists())
            .andExpect(jsonPath("$.fields.password").exists())
            .andExpect(content().string(not(containsString("shortpw99"))));
        assertThat(output.getAll()).doesNotContain("shortpw99");
    }

    @Test
    void aPasswordOver72BytesIsRefused() throws Exception {
        // 30 Sinhala letters are 90 bytes
        post("/api/auth/register", null, credentials(newName(), "\u0d85".repeat(30))).andExpect(status().isBadRequest());
    }

    @Test
    void logoutCancelsTheTokenAtOnce() throws Exception {
        String token = newUserToken();
        post("/api/auth/logout", token, null).andExpect(status().isNoContent());
        get("/api/me", token).andExpect(status().isUnauthorized());
    }

    @Test
    void anExpiredTokenIsRefused() throws Exception {
        String name = register(newName());
        String token = tokenFor(name);
        database.update("""
            update login_tokens set expires_at = dateadd('SECOND', -1, current_timestamp)
            where user_id = (select id from app_users where username = ?)""", name);
        get("/api/me", token).andExpect(status().isUnauthorized());
    }

    @Test
    void changingThePasswordLogsOutEverywhere() throws Exception {
        String name = register(newName());
        String first = tokenFor(name);
        String second = tokenFor(name);
        String body = "{\"currentPassword\":\"%s\",\"newPassword\":\"another-pass-2\"}";

        post("/api/me/password", first, body.formatted("wrong-password-1")).andExpect(status().isForbidden());
        get("/api/me", second).andExpect(status().isOk());

        post("/api/me/password", first, body.formatted(PASSWORD)).andExpect(status().isNoContent());
        get("/api/me", first).andExpect(status().isUnauthorized());
        get("/api/me", second).andExpect(status().isUnauthorized());
        login(name, PASSWORD).andExpect(status().isUnauthorized());
        login(name, "another-pass-2").andExpect(status().isOk());
    }

    @Test
    void deletingAnAccountDeletesItsData() throws Exception {
        String name = register(newName());
        String token = tokenFor(name);
        post("/api/notes", token, "{\"text\":\"delete me " + name + "\"}").andExpect(status().isCreated());

        call(HttpMethod.DELETE, "/api/me", token, "{\"password\":\"wrong-password-1\"}").andExpect(status().isForbidden());
        call(HttpMethod.DELETE, "/api/me", token, "{\"password\":\"" + PASSWORD + "\"}").andExpect(status().isNoContent());

        get("/api/me", token).andExpect(status().isUnauthorized());
        assertThat(database.queryForObject("select count(*) from notes where text = ?", Integer.class, "delete me " + name)).isZero();
        assertThat(database.queryForObject("select count(*) from app_users where username = ?", Integer.class, name)).isZero();
    }

    @Test
    void tooManyWrongPasswordsAreStoppedEvenIfTheNextOneIsRight() throws Exception {
        String name = register(newName());
        for (int i = 0; i < 5; i++) {
            login(name, "wrong-password-1").andExpect(status().isUnauthorized());
        }
        login(name, PASSWORD).andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        // The owner, at another address, is not locked out.
        callFrom("10.9.9.9", HttpMethod.POST, "/api/auth/login", null, credentials(name, PASSWORD))
            .andExpect(status().isOk());
    }

    @Test
    void oneAddressCannotTryManyUsernames() throws Exception {
        for (int i = 0; i < 20; i++) {
            login("guess_" + i, "wrong-password-1").andExpect(status().isUnauthorized());
        }
        login("guess_20", "wrong-password-1").andExpect(status().isTooManyRequests());
    }

    @Test
    void aStolenTokenCannotBeUsedToGuessThePassword() throws Exception {
        String token = newUserToken();
        String wrong = "{\"password\":\"wrong-password-1\"}";
        for (int i = 0; i < 5; i++) {
            call(HttpMethod.DELETE, "/api/me", token, wrong).andExpect(status().isForbidden());
        }
        call(HttpMethod.DELETE, "/api/me", token, wrong).andExpect(status().isTooManyRequests());
    }
}
