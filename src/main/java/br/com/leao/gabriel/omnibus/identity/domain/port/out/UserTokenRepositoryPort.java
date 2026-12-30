package br.com.leao.gabriel.omnibus.identity.domain.port.out;

import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import java.util.Optional;

/**
 * Port de saída para persistência e recuperação de instâncias de {@link UserToken}.
 */
public interface UserTokenRepositoryPort {

  /**
   * Salva um token de usuário.
   *
   * @param token token a ser persistido
   * @return o token persistido
   */
  UserToken save(UserToken token);

  /**
   * Busca o token mais recente para o usuário e tipo informados, independentemente do status.
   */
  Optional<UserToken> findLatestByUserIdAndType(String userId, TokenType type);

  /**
   * Executa o flush das operações pendentes de persistência de tokens.
   */
  void flush();

  /**
   * Busca o token ativo de um usuário.
   *
   * @param userId identificador do usuário
   * @return o token ativo, se existir
   */
  Optional<UserToken> findActiveByUserId(String userId);

  /**
   * Busca um token não expirado e não utilizado pelo hash e tipo.
   */
  Optional<UserToken> findActiveByTokenHash(String tokenHash, TokenType type);
}
