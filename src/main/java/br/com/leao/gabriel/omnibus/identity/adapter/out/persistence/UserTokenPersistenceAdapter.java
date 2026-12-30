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
 * Adaptador de persistência que implementa {@link UserTokenRepositoryPort} com JPA/PostgreSQL.
 */
@Component
@RequiredArgsConstructor
public class UserTokenPersistenceAdapter implements UserTokenRepositoryPort {

  private final UserTokenJpaRepository jpaRepository;
  private final UserTokenPersistenceMapper mapper;

  /**
   * Salva um token de usuário.
   *
   * @param token token de domínio a ser persistido
   * @return o token persistido
   */
  @Override
  public UserToken save(UserToken token) {
    UserTokenJpaEntity entity = mapper.toEntity(token);
    UserTokenJpaEntity saved = jpaRepository.save(entity);
    return mapper.toDomain(saved);
  }

  /**
   * Busca o token mais recente emitido para um usuário e tipo.
   *
   * @param userId identificador do usuário
   * @param type   tipo do token
   * @return o token correspondente mais recente, se existir
   */
  @Override
  public Optional<UserToken> findLatestByUserIdAndType(String userId, TokenType type) {
    return jpaRepository
        .findFirstByUserIdAndTokenTypeOrderByCreatedAtDesc(UUID.fromString(userId), type)
        .map(mapper::toDomain);
  }

  /**
   * Executa o flush das operações pendentes de persistência de tokens.
   */
  @Override
  public void flush() {
    jpaRepository.flush();
  }

  /**
   * Busca o token atualmente ativo para o usuário especificado, travando a linha para que emissões
   * concorrentes do mesmo usuário se serializem em vez de disputar.
   *
   * @param userId identificador do usuário
   */
  @Override
  public Optional<UserToken> findActiveByUserId(String userId) {
    return jpaRepository
        .findByUserIdAndTokenStatusForUpdate(UUID.fromString(userId), TokenStatus.ACTIVE)
        .map(mapper::toDomain);
  }

  /**
   * Busca o token ativo correspondente ao hash e tipo informados, sem precisar saber previamente a
   * qual usuário ele pertence.
   *
   * <p>Essa busca é usada por fluxos que recebem apenas o próprio token, como o link de ativação de
   * colaboradores. Um token está ativo quando não foi revogado nem usado e ainda não expirou no
   * momento da chamada.
   *
   * <p>Diferentemente de {@link #findActiveByUserId(String)}, esta consulta não trava a linha.
   * Chamadores que precisam garantir uso único sob concorrência devem adotar uma salvaguarda
   * adicional, como bloqueio otimista.
   *
   * @param tokenHash hash do token em texto claro, produzido pelo port gerador correspondente
   * @param type      finalidade para a qual o token deve ter sido emitido
   * @return o token ativo correspondente, se existir
   */
  @Override
  public Optional<UserToken> findActiveByTokenHash(String tokenHash, TokenType type) {
    return jpaRepository
        .findActiveByTokenHash(tokenHash, type, Instant.now())
        .map(mapper::toDomain);
  }
}
