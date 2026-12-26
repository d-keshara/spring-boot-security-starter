package com.dkezara.starter;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;

class AccessTest extends ApiTest {

    @ParameterizedTest
    @ValueSource(strings = {"/api/me", "/api/notes", "/api/notes/1", "/api/admin/users", "/", "/anything", "/h2-console"})
    void nothingPrivateOpensWithoutALogin(String path) throws Exception {
        get(path, null).andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"));
        get(path, "made-up-token").andExpect(status().isUnauthorized());
    }

    @Test
    void anAddressWithoutARuleIsRefusedEvenAfterLogin() throws Exception {
        get("/anything", newUserToken()).andExpect(status().isForbidden());
    }

    @Test
    void aPersonCanManageTheirOwnNotes() throws Exception {
        String token = newUserToken();
        Integer id = read(post("/api/notes", token, "{\"text\":\"Buy tea\"}").andExpect(status().isCreated()), "$.id");
        get("/api/notes/" + id, token).andExpect(status().isOk()).andExpect(jsonPath("$.text").value("Buy tea"));
        get("/api/notes", token).andExpect(jsonPath("$", hasSize(1)));
        call(HttpMethod.DELETE, "/api/notes/" + id, token, null).andExpect(status().isNoContent());
        get("/api/notes/" + id, token).andExpect(status().isNotFound());
    }

    @Test
    void aPersonCannotReachSomeoneElsesNote() throws Exception {
        String owner = newUserToken();
        String other = newUserToken();
        Integer id = read(post("/api/notes", owner, "{\"text\":\"Private\"}"), "$.id");

        get("/api/notes/" + id, other).andExpect(status().isNotFound());
        call(HttpMethod.DELETE, "/api/notes/" + id, other, null).andExpect(status().isNotFound());
        get("/api/notes", other).andExpect(jsonPath("$", hasSize(0)));
        get("/api/notes/" + id, owner).andExpect(status().isOk());
    }

    @Test
    void onlyAnAdminCanUseAdminPages() throws Exception {
        String user = newUserToken();
        get("/api/admin/users", user).andExpect(status().isForbidden());
        call(HttpMethod.PUT, "/api/admin/users/1/enabled", user, "{\"enabled\":false}").andExpect(status().isForbidden());

        get("/api/admin/users", tokenFor("boss")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].username").value("boss"))
            .andExpect(content().string(not(containsString("$2"))));
    }

    @Test
    void aDisabledUserIsOutAtOnceAndCanBeEnabledAgain() throws Exception {
        String name = register(newName());
        String token = tokenFor(name);
        Integer id = read(get("/api/me", token), "$.id");
        String admin = tokenFor("boss");
        String path = "/api/admin/users/" + id + "/enabled";

        call(HttpMethod.PUT, path, admin, "{\"enabled\":false}").andExpect(status().isOk());
        get("/api/me", token).andExpect(status().isUnauthorized());
        login(name, PASSWORD).andExpect(status().isUnauthorized());

        call(HttpMethod.PUT, path, admin, "{\"enabled\":true}").andExpect(status().isOk());
        get("/api/me", token).andExpect(status().isUnauthorized()); // the old token stays cancelled
        login(name, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void anAdminCannotDisableThemselves() throws Exception {
        String admin = tokenFor("boss");
        Integer id = read(get("/api/me", admin), "$.id");
        call(HttpMethod.PUT, "/api/admin/users/" + id + "/enabled", admin, "{\"enabled\":false}")
            .andExpect(status().isBadRequest());
    }

    @Test
    void badRequestsGetShortSafeAnswers() throws Exception {
        String token = newUserToken();
        for (String body : new String[] {"{broken", "{}", "{\"text\":\"  \"}", "{\"text\":\"" + "a".repeat(2001) + "\"}"}) {
            post("/api/notes", token, body).andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("Exception"))))
                .andExpect(content().string(not(containsString("com.dkezara"))));
        }
        get("/api/notes/abc", token).andExpect(status().isBadRequest());
        call(HttpMethod.PUT, "/api/notes", token, "{}").andExpect(status().isMethodNotAllowed());
    }

    @Test
    void securityHeadersAreSent() throws Exception {
        get("/api/me", newUserToken())
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().string("X-Frame-Options", "DENY"))
            .andExpect(header().string("Cache-Control", containsString("no-store")))
            .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
            .andExpect(header().doesNotExist("Set-Cookie"));
    }
}
