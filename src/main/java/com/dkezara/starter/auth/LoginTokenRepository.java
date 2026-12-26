package com.dkezara.starter.auth;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface LoginTokenRepository extends JpaRepository<LoginToken, String> {

    @Query("select t from LoginToken t join fetch t.user u where t.hash = :hash and t.expiresAt > :now and u.enabled")
    Optional<LoginToken> findValid(String hash, Instant now);

    @Modifying
    @Query("delete from LoginToken t where t.hash = :hash")
    void deleteByHash(String hash);

    @Modifying
    @Query("delete from LoginToken t where t.user.id = :userId")
    void deleteByUserId(Long userId);

    @Modifying
    @Query("delete from LoginToken t where t.expiresAt <= :now")
    void deleteExpired(Instant now);
}
