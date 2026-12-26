package com.dkezara.starter.auth;

import com.dkezara.starter.error.ApiException;
import com.dkezara.starter.user.Role;
import com.dkezara.starter.user.User;
import com.dkezara.starter.user.UserRepository;
import com.dkezara.starter.user.UserView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** There is no role field here, so nobody can register as an admin. */
    public record Register(
        @NotNull @Pattern(regexp = Usernames.PATTERN, message = "must be 3 to 30 letters, numbers or _") String username,
        @NotNull @Size(min = 12, max = 64) String password) { }

    public record Login(@NotBlank @Size(max = 30) String username, @NotBlank @Size(max = 64) String password) { }

    public record Token(String token) { }

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserRepository users;
    private final Passwords passwords;
    private final TokenService tokens;
    private final RateLimiter limiter;

    AuthController(UserRepository users, Passwords passwords, TokenService tokens, RateLimiter limiter) {
        this.users = users;
        this.passwords = passwords;
        this.tokens = tokens;
        this.limiter = limiter;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView register(@Valid @RequestBody Register request, HttpServletRequest http) {
        limiter.countAddress(http.getRemoteAddr());
        String username = Usernames.normalise(request.username());
        User user = new User(username, passwords.hash(request.password()), Role.USER);
        try {
            // The database decides if a name is taken, so two requests at once cannot both win.
            return UserView.of(users.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "This username is taken.");
        }
    }

    @PostMapping("/login")
    public Token login(@Valid @RequestBody Login request, HttpServletRequest http) {
        String username = Usernames.normalise(request.username());
        String key = username + "|" + http.getRemoteAddr();
        limiter.countAddress(http.getRemoteAddr());
        limiter.countAccount(key);

        Optional<User> user = users.findByUsername(username);
        if (!passwords.matches(user, request.password()) || !user.get().isEnabled()) {
            // Log the account number, not what was typed: people type passwords in the wrong box.
            log.warn("Login failed for user id {}", user.map(User::getId).orElse(null));
            throw new ApiException(HttpStatus.UNAUTHORIZED, "The username or password is not correct.");
        }
        limiter.clearAccount(key);
        log.info("Login succeeded for user id {}", user.get().getId());
        return new Token(tokens.create(user.get()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest http) {
        tokens.delete(TokenFilter.readToken(http)); // not null: only a logged-in user gets here
    }
}
