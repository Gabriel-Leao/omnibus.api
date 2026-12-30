package br.com.leao.gabriel.omnibus.identity.adapter.out.mapper;

import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.UserTokenJpaEntity;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import java.util.UUID;
import org.mapstruct.Mapper;

/**
 * Mapeia entre {@link UserToken} e {@link UserTokenJpaEntity}.
 */
@Mapper(componentModel = "spring")
public interface UserTokenPersistenceMapper {

  /**
   * Converte um {@link UserToken} de domínio em sua representação de entidade JPA.
   */
  default UserTokenJpaEntity toEntity(UserToken token) {
    return UserTokenJpaEntity.builder()
        .id(token.getId())
        .userId(UUID.fromString(token.getUserId()))
        .tokenHash(token.getCodeHash())
        .tokenType(token.getType())
        .targetEmail(token.getTargetEmail())
        .attempts(token.getAttempts())
        .tokenStatus(token.getTokenStatus())
        .expiresAt(token.getExpiresAt())
        .createdAt(token.getCreatedAt())
        .usedAt(token.getUsedAt())
        .revokedAt(token.getRevokedAt())
        .build();
  }

  /**
   * Converte uma {@link UserTokenJpaEntity} em sua representação de domínio.
   */
  default UserToken toDomain(UserTokenJpaEntity entity) {
    return UserToken.reconstruct(
        entity.getId(),
        entity.getUserId().toString(),
        entity.getTokenHash(),
        entity.getTokenType(),
        entity.getTargetEmail(),
        entity.getAttempts(),
        entity.getTokenStatus(),
        entity.getExpiresAt(),
        entity.getCreatedAt(),
        entity.getUsedAt(),
        entity.getRevokedAt());
  }
}
