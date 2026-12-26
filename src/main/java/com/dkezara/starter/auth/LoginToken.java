package com.dkezara.starter.auth;

import com.dkezara.starter.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** We store only a hash, so a copy of the database does not contain usable tokens. */
@Entity
@Table(name = "login_tokens")
class LoginToken {

    @Id
    @Column(length = 64)
    private String hash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @Column(nullable = false)
    private Instant expiresAt;

    protected LoginToken() { } // needed by JPA

    LoginToken(String hash, User user, Instant expiresAt) {
        this.hash = hash;
        this.user = user;
        this.expiresAt = expiresAt;
    }

    User getUser() { return user; }
}
