package com.dkezara.starter.auth;

import com.dkezara.starter.user.Role;

/** The person making the request, taken from their token. */
public record CurrentUser(Long id, Role role) { }
