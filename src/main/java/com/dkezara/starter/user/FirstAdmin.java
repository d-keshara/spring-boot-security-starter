package com.dkezara.starter.user;

import com.dkezara.starter.auth.Passwords;
import com.dkezara.starter.auth.Usernames;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Creates the first admin from environment variables, if they are set. */
@Component
class FirstAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdmin.class);

    private final UserRepository users;
    private final Passwords passwords;
    private final String username;
    private final String password;

    FirstAdmin(UserRepository users, Passwords passwords,
               @Value("${app.admin.username}") String username, @Value("${app.admin.password}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (username.isBlank() && password.isBlank()) {
            return;
        }
        if (!username.matches(Usernames.PATTERN) || password.length() < 12 || password.length() > 64) {
            throw new IllegalStateException(
                "ADMIN_USERNAME must be 3 to 30 letters, numbers or _ and ADMIN_PASSWORD must be 12 to 64 characters.");
        }
        String name = Usernames.normalise(username);
        users.findByUsername(name).ifPresentOrElse(
            existing -> {
                // Never promote: someone else may have registered this name first.
                if (existing.getRole() != Role.ADMIN) {
                    log.warn("ADMIN_USERNAME belongs to a normal user, so no admin was created.");
                }
            },
            () -> {
                users.save(new User(name, passwords.hash(password), Role.ADMIN));
                log.info("First admin created.");
            });
    }
}
