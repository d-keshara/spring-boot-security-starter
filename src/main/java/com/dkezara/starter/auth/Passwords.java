package com.dkezara.starter.auth;

import com.dkezara.starter.error.ApiException;
import com.dkezara.starter.user.User;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Everything that touches a password goes through here. */
@Component
public class Passwords {

    private final PasswordEncoder encoder;
    private final RateLimiter limiter;
    private final String unusedHash;

    Passwords(PasswordEncoder encoder, RateLimiter limiter) {
        this.encoder = encoder;
        this.limiter = limiter;
        this.unusedHash = encoder.encode("no account has this password");
    }

    public String hash(String password) {
        // BCrypt can only use 72 bytes. Some letters, such as Sinhala, take 3 bytes each.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This password is too long. Use a shorter one.");
        }
        return encoder.encode(password);
    }

    /**
     * Does the same slow work when the user does not exist.
     * Otherwise a fast answer would reveal which usernames are real.
     */
    boolean matches(Optional<User> user, String password) {
        boolean correct = encoder.matches(password, user.map(User::getPasswordHash).orElse(unusedHash));
        return correct && user.isPresent();
    }

    /** Ask for the password again before a sensitive change, in case a token was stolen. */
    public void confirm(User user, String password) {
        String key = "confirm:" + user.getId();
        limiter.countAccount(key);
        if (!encoder.matches(password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "The password is not correct.");
        }
        limiter.clearAccount(key);
    }
}
