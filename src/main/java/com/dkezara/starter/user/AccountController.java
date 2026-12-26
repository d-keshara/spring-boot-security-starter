package com.dkezara.starter.user;

import com.dkezara.starter.auth.CurrentUser;
import com.dkezara.starter.auth.Passwords;
import com.dkezara.starter.auth.TokenService;
import com.dkezara.starter.error.ApiException;
import com.dkezara.starter.note.NoteRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** A person's own account. The user always comes from the token, never from the request. */
@RestController
@RequestMapping("/api/me")
public class AccountController {

    public record ChangePassword(
        @NotBlank @Size(max = 64) String currentPassword,
        @NotNull @Size(min = 12, max = 64) String newPassword) { }

    public record DeleteAccount(@NotBlank @Size(max = 64) String password) { }

    private final UserRepository users;
    private final NoteRepository notes;
    private final TokenService tokens;
    private final Passwords passwords;

    AccountController(UserRepository users, NoteRepository notes, TokenService tokens, Passwords passwords) {
        this.users = users;
        this.notes = notes;
        this.tokens = tokens;
        this.passwords = passwords;
    }

    @GetMapping
    public UserView me(@AuthenticationPrincipal CurrentUser me) {
        return UserView.of(load(me));
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void changePassword(@AuthenticationPrincipal CurrentUser me, @Valid @RequestBody ChangePassword request) {
        User user = load(me);
        passwords.confirm(user, request.currentPassword());
        user.setPasswordHash(passwords.hash(request.newPassword()));
        tokens.deleteAll(user); // log out everywhere, in case someone else has a token
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void deleteAccount(@AuthenticationPrincipal CurrentUser me, @Valid @RequestBody DeleteAccount request) {
        User user = load(me);
        passwords.confirm(user, request.password());
        tokens.deleteAll(user);
        notes.deleteByOwnerId(user.getId());
        users.delete(user);
    }

    private User load(CurrentUser me) {
        return users.findById(me.id()).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Log in first."));
    }
}
