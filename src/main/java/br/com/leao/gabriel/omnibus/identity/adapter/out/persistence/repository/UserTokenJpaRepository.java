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
 * Repositório Spring Data JPA para {@link UserTokenJpaEntity}.
 */
public interface UserTokenJpaRepository extends JpaRepository<UserTokenJpaEntity, Long> {

  /**
   * Busca o token criado mais recentemente para um usuário e tipo, independentemente do status.
   *
   * <p>A query é derivada pelo Spring Data a partir do nome do método. Os resultados são ordenados
   * por data de criação decrescente e apenas a primeira linha é retornada.
   *
   * @param userId    identificador do usuário titular do token
   * @param tokenType finalidade para a qual o token foi emitido
   * @return o token correspondente mais recente, se existir
   */
  Optional<UserTokenJpaEntity> findFirstByUserIdAndTokenTypeOrderByCreatedAtDesc(
      UUID userId, TokenType tokenType);

  /**
   * Busca o token atualmente ativo de um usuário aplicando trava pessimista de escrita na linha.
   *
   * <p>A trava força requisições concorrentes de emissão para o mesmo usuário (ex.: duplo envio) a
   * se serializarem em vez de disputarem o índice único parcial {@code ux_user_token_one_active}.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT t FROM UserTokenJpaEntity t WHERE t.userId = :userId AND t.tokenStatus = :status")
  Optional<UserTokenJpaEntity> findByUserIdAndTokenStatusForUpdate(
      @Param("userId") UUID userId, @Param("status") TokenStatus status);

  /**
   * Busca o token ativo com o hash e tipo informados.
   *
   * <p>Um token está ativo quando não foi revogado, não foi utilizado e expira após o instante
   * fornecido. O instante de comparação é passado como parâmetro, em vez do relógio do banco,
   * deixando o comportamento determinístico em testes.
   *
   * <p>A consulta retorna no máximo uma linha apenas quando o hash identifica um único token — o
   * que vale para tokens aleatórios de ativação de 256 bits, mas não para códigos numéricos de seis
   * dígitos, que podem colidir entre usuários.
   *
   * @param hash hash do token em texto claro
   * @param type finalidade para a qual o token foi emitido
   * @param now  instante usado para avaliar a expiração
   * @return o token ativo correspondente, se existir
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
