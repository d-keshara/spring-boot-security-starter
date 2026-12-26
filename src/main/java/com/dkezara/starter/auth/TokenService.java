package com.dkezara.starter.auth;

import com.dkezara.starter.user.User;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates, checks and cancels login tokens. */
@Service
public class TokenService {

    private final LoginTokenRepository tokens;
    private final Clock clock;
    private final Duration lifetime;
    private final SecureRandom random = new SecureRandom();

    TokenService(LoginTokenRepository tokens, Clock clock, @Value("${app.token-lifetime}") Duration lifetime) {
        this.tokens = tokens;
        this.clock = clock;
        this.lifetime = lifetime;
    }

    /** Returns the token. This is the only time it exists in readable form here. */
    @Transactional
    public String create(User user) {
        byte[] bytes = new byte[32]; // 256 random bits: far too many to guess
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new LoginToken(hash(token), user, clock.instant().plus(lifetime)));
        return token;
    }

    @Transactional(readOnly = true)
    public Optional<CurrentUser> find(String token) {
        return tokens.findValid(hash(token), clock.instant())
            .map(LoginToken::getUser)
            .map(user -> new CurrentUser(user.getId(), user.getRole()));
    }

    @Transactional
    public void delete(String token) {
        tokens.deleteByHash(hash(token));
    }

    @Transactional
    public void deleteAll(User user) {
        tokens.deleteByUserId(user.getId());
    }

    @Scheduled(fixedDelayString = "PT1H")
    @Transactional
    public void deleteExpired() {
        tokens.deleteExpired(clock.instant());
    }

    /** A fast hash is fine here because the token is random. Passwords need a slow one. */
    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every Java version includes SHA-256
        }
    }
}
