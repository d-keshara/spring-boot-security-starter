package com.dkezara.starter.auth;

import java.util.Locale;

public final class Usernames {

    public static final String PATTERN = "[A-Za-z0-9_]{3,30}";

    private Usernames() { }

    /** "Nimal" and "nimal" must be the same account. */
    public static String normalise(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}
