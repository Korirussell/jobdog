package dev.jobdog.backend.support;

import dev.jobdog.backend.auth.session.SessionCookie;
import jakarta.servlet.http.Cookie;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

public final class TestAccounts {

    public static final String ORIGIN = "https://jobdog.dev";

    private TestAccounts() {
    }

    public record Account(String email, Cookie session) {
    }

    public static Account register(MockMvc mvc) throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        MockHttpServletResponse response = mvc.perform(post("/api/v1/auth/register")
                .header("Origin", ORIGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"correct horse battery\",\"displayName\":\"Test Person\"}".formatted(email))
                .with(request -> {
                    ThreadLocalRandom random = ThreadLocalRandom.current();
                    request.setRemoteAddr("10." + random.nextInt(256) + "." + random.nextInt(256) + "." + random.nextInt(256));
                    return request;
                })).andReturn().getResponse();
        Matcher cookie = Pattern.compile(SessionCookie.NAME + "=([^;]+)").matcher(String.valueOf(response.getHeader("Set-Cookie")));
        if (!cookie.find()) {
            throw new AssertionError("No session after registering: " + response.getStatus() + " " + response.getContentAsString());
        }
        return new Account(email, new Cookie(SessionCookie.NAME, cookie.group(1)));
    }
}
