package com.dkezara.starter;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Starts the whole app once and gives the tests short ways to call it. All data is made up. */
@SpringBootTest(properties = {"app.admin.username=boss", "app.admin.password=" + ApiTest.PASSWORD})
@AutoConfigureMockMvc
abstract class ApiTest {

    static final String PASSWORD = "made-up-pass-1"; // leak-check: allow

    private static final AtomicInteger next = new AtomicInteger(1);

    @Autowired
    private MockMvc mvc;

    /** Each test calls from its own address, so rate limits in one test do not affect another. */
    private final String address = "10.0.0." + next.getAndIncrement();

    ResultActions call(HttpMethod method, String path, String token, String json) throws Exception {
        return callFrom(address, method, path, token, json);
    }

    ResultActions callFrom(String from, HttpMethod method, String path, String token, String json) throws Exception {
        var request = request(method, path).with(r -> {
            r.setRemoteAddr(from);
            return r;
        });
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    ResultActions get(String path, String token) throws Exception {
        return call(HttpMethod.GET, path, token, null);
    }

    ResultActions post(String path, String token, String json) throws Exception {
        return call(HttpMethod.POST, path, token, json);
    }

    ResultActions login(String username, String password) throws Exception {
        return post("/api/auth/login", null, credentials(username, password));
    }

    static String credentials(String username, String password) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password);
    }

    static String newName() {
        return "user_" + next.getAndIncrement();
    }

    String register(String username) throws Exception {
        post("/api/auth/register", null, credentials(username, PASSWORD)).andExpect(status().isCreated());
        return username;
    }

    String tokenFor(String username) throws Exception {
        return read(login(username, PASSWORD).andExpect(status().isOk()), "$.token");
    }

    String newUserToken() throws Exception {
        return tokenFor(register(newName()));
    }

    static <T> T read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
    }
}
