package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence;

import br.com.leao.gabriel.omnibus.identity.adapter.out.mapper.UserTokenPersistenceMapper;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.UserTokenJpaEntity;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.repository.UserTokenJpaRepository;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Persistence adapter implementing {@link UserTokenRepositoryPort} using JPA/PostgreSQL.
 */
@Component
@RequiredArgsConstructor
public class UserTokenPersistenceAdapter implements UserTokenRepositoryPort {

  private final UserTokenJpaRepository jpaRepository;
  private final UserTokenPersistenceMapper mapper;

  /**
   * Saves a user token.
   *
   * @param token the domain token to persist
   * @return the persisted token
   */
  @Override
  public UserToken save(UserToken token) {
    UserTokenJpaEntity entity = mapper.toEntity(token);
    UserTokenJpaEntity saved = jpaRepository.save(entity);
    return mapper.toDomain(saved);
  }

  /**
   * Finds the latest token issued for a user and token type.
   *
   * @param userId the user's identifier
   * @param type   the token type
   * @return the latest matching token, if one exists
   */
  @Override
  public Optional<UserToken> findLatestByUserIdAndType(String userId, TokenType type) {
    return jpaRepository
        .findFirstByUserIdAndTokenTypeOrderByCreatedAtDesc(UUID.fromString(userId), type)
        .map(mapper::toDomain);
  }

  /**
   * Flushes pending token persistence operations.
   */
  @Override
  public void flush() {
    jpaRepository.flush();
  }

  /**
   * Finds the currently active token for the specified user, locking the row so concurrent issuance
   * requests for the same user serialise instead of racing.
   *
   * @param userId the user's identifier
   */
  @Override
  public Optional<UserToken> findActiveByUserId(String userId) {
    return jpaRepository
        .findByUserIdAndTokenStatusForUpdate(UUID.fromString(userId), TokenStatus.ACTIVE)
        .map(mapper::toDomain);
  }

  /**
   * Finds the active token matching the given hash and type, without needing to know which user it
   * belongs to.
   *
   * <p>This is the lookup used by flows that receive only the token itself, such as the staff
   * activation link, where no user identifier accompanies the request. A token is active when it
   * has been neither revoked nor used and has not yet expired at the moment of the call.
   *
   * <p>Unlike {@link #findActiveByUserId(String)}, this query does not lock the row. Callers that
   * must guarantee single use under concurrent requests therefore need an additional safeguard,
   * such as optimistic locking.
   *
   * @param tokenHash the hash of the plain-text token, as produced by the matching generator port
   * @param type      the purpose the token must have been issued for
   * @return the active token, if one matches
   */
  @Override
  public Optional<UserToken> findActiveByTokenHash(String tokenHash, TokenType type) {
    return jpaRepository
        .findActiveByTokenHash(tokenHash, type, Instant.now())
        .map(mapper::toDomain);
  }
}
