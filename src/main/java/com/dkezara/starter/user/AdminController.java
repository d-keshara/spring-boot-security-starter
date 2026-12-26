package com.dkezara.starter.user;

import com.dkezara.starter.auth.CurrentUser;
import com.dkezara.starter.auth.TokenService;
import com.dkezara.starter.error.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Only admins get here: see the /api/admin rule in SecurityConfig. */
@RestController
@RequestMapping("/api/admin/users")
public class AdminController {

    public record SetEnabled(@NotNull Boolean enabled) { }

    private static final int PAGE_SIZE = 50;

    private final UserRepository users;
    private final TokenService tokens;

    AdminController(UserRepository users, TokenService tokens) {
        this.users = users;
        this.tokens = tokens;
    }

    @GetMapping
    public List<UserView> list(@RequestParam(defaultValue = "0") int page) {
        if (page < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page must be 0 or more.");
        }
        return users.findAll(PageRequest.of(page, PAGE_SIZE, Sort.by("id"))).map(UserView::of).getContent();
    }

    @PutMapping("/{id}/enabled")
    @Transactional
    public UserView setEnabled(@AuthenticationPrincipal CurrentUser me, @PathVariable Long id,
                               @Valid @RequestBody SetEnabled request) {
        if (id.equals(me.id())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot change your own account here.");
        }
        User user = users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        user.setEnabled(request.enabled());
        if (!request.enabled()) {
            tokens.deleteAll(user);
        }
        return UserView.of(user);
    }
}
