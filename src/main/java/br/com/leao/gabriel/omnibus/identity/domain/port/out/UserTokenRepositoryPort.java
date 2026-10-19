package br.com.leao.gabriel.omnibus.identity.domain.port.out;

import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import java.util.Optional;

/**
 * Output port for persisting and retrieving {@link UserToken} instances.
 */
public interface UserTokenRepositoryPort {

  /**
   * Saves a user token.
   *
   * @param token the token to persist
   * @return the persisted token
   */
  UserToken save(UserToken token);

  /**
   * Finds the most recent token for the given user and type, regardless of state.
   */
  Optional<UserToken> findLatestByUserIdAndType(String userId, TokenType type);

  /**
   * Flushes pending token persistence operations.
   */
  void flush();

  /**
   * Finds the active token for a user.
   *
   * @param userId the user's identifier
   * @return the active token, if one exists
   */
  Optional<UserToken> findActiveByUserId(String userId);

  /**
   * Finds a non-expired, unused token by its hash and type.
   */
  Optional<UserToken> findActiveByTokenHash(String tokenHash, TokenType type);
}
