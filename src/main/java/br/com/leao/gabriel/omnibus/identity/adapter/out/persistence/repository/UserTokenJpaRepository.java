package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.repository;

import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.UserTokenJpaEntity;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link UserTokenJpaEntity}.
 */
public interface UserTokenJpaRepository extends JpaRepository<UserTokenJpaEntity, Long> {

  /**
   * Finds the most recently created token for a user and token type, regardless of its status.
   *
   * <p>The query is derived by Spring Data from the method name. Results are ordered by creation
   * time, newest first, and only the first row is returned.
   *
   * @param userId    the identifier of the user that owns the token
   * @param tokenType the purpose the token was issued for
   * @return the latest matching token, if one exists
   */
  Optional<UserTokenJpaEntity> findFirstByUserIdAndTokenTypeOrderByCreatedAtDesc(
      UUID userId, TokenType tokenType);

  /**
   * Finds the currently active token for a user, taking a pessimistic write lock on the row.
   *
   * <p>The lock forces concurrent issuance requests for the same user (e.g. a double-submitted
   * resend) to serialise instead of racing to revoke/insert around the
   * {@code ux_user_token_one_active} partial unique index.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT t FROM UserTokenJpaEntity t WHERE t.userId = :userId AND t.tokenStatus = :status")
  Optional<UserTokenJpaEntity> findByUserIdAndTokenStatusForUpdate(
      @Param("userId") UUID userId, @Param("status") TokenStatus status);

  /**
   * Finds the active token with the given hash and type.
   *
   * <p>A token is active when it has not been revoked, has not been used, and expires after the
   * supplied instant. The comparison instant is a parameter, rather than the database clock, so
   * that callers decide what "now" means and tests stay deterministic.
   *
   * <p>The query returns at most one row only if the hash identifies a single token. That holds for
   * the 256-bit random activation tokens, whose hashes are effectively unique, but not for
   * six-digit one-time codes, which can repeat across users. Callers must therefore query with a
   * token type whose credentials carry that guarantee.
   *
   * @param hash the hash of the plain-text token
   * @param type the purpose the token must have been issued for
   * @param now  the instant against which expiration is evaluated
   * @return the active token, if one matches
   */
  @Query(
      """
      select t from UserTokenJpaEntity t
       where t.tokenHash = :hash
         and t.tokenType = :type
         and t.revokedAt is null
         and t.usedAt is null
         and t.expiresAt > :now
      """)
  Optional<UserTokenJpaEntity> findActiveByTokenHash(
      @Param("hash") String hash, @Param("type") TokenType type, @Param("now") Instant now);
}
