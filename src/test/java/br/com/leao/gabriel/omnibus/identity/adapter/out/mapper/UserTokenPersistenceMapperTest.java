package br.com.leao.gabriel.omnibus.identity.adapter.out.mapper;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.UserTokenJpaEntity;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UserTokenPersistenceMapperTest {

  private static final String CODE_HASH = "hashed-code";

  private final UserTokenPersistenceMapper mapper = new UserTokenPersistenceMapper() {};

  @Test
  @DisplayName("Should store the code hash in the token hash column and never a plain code")
  void shouldMapDomainToEntity() {
    // given
    UserToken token =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.PASSWORD_RESET)
            .registerFailedAttempt();

    // when
    UserTokenJpaEntity entity = mapper.toEntity(token);

    // then
    assertThat(entity.getId()).isEqualTo(token.getId());
    assertThat(entity.getUserId()).isEqualTo(UUID.fromString(CUSTOMER_ID));
    assertThat(entity.getTokenHash()).isEqualTo(CODE_HASH);
    assertThat(entity.getTokenType()).isEqualTo(TokenType.PASSWORD_RESET);
    assertThat(entity.getAttempts()).isEqualTo(1);
    assertThat(entity.getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
    assertThat(entity.getExpiresAt()).isEqualTo(token.getExpiresAt());
    assertThat(entity.getCreatedAt()).isEqualTo(token.getCreatedAt());
    assertThat(entity.getUsedAt()).isNull();
    assertThat(entity.getRevokedAt()).isNull();
  }

  @Test
  @DisplayName("Should keep the target email of an email change token")
  void shouldKeepTargetEmail() {
    // given
    UserToken token =
        UserToken.issueForEmailChange(
            CUSTOMER_ID, CODE_HASH, "new@example.com", Instant.now().plusSeconds(900));

    // when
    UserTokenJpaEntity entity = mapper.toEntity(token);

    // then
    assertThat(entity.getTargetEmail()).isEqualTo("new@example.com");
    assertThat(entity.getTokenType()).isEqualTo(TokenType.EMAIL_CHANGE);
  }

  @Test
  @DisplayName("Should rebuild a used token with its usage date")
  void shouldRoundTripUsedToken() {
    // given
    UserToken used =
        IdentityFixtures.token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.USED,
            1,
            java.time.Duration.ofMinutes(10),
            java.time.Duration.ofMinutes(5));

    // when
    UserToken rebuilt = mapper.toDomain(mapper.toEntity(used));

    // then
    assertThat(rebuilt.getId()).isEqualTo(used.getId());
    assertThat(rebuilt.getUserId()).isEqualTo(CUSTOMER_ID);
    assertThat(rebuilt.getCodeHash()).isEqualTo(CODE_HASH);
    assertThat(rebuilt.getTokenStatus()).isEqualTo(TokenStatus.USED);
    assertThat(rebuilt.getUsedAt()).isEqualTo(used.getUsedAt());
    assertThat(rebuilt.getAttempts()).isEqualTo(1);
    assertThat(rebuilt.isUsable()).isFalse();
  }
}
