package com.dkezara.starter.user;

/** What we show about a user. The password hash is never part of it. */
public record UserView(Long id, String username, Role role, boolean enabled) {

    public static UserView of(User user) {
        return new UserView(user.getId(), user.getUsername(), user.getRole(), user.isEnabled());
    }
}
