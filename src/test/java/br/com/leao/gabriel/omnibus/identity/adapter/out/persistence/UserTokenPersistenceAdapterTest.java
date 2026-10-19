package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.adapter.out.mapper.UserTokenPersistenceMapper;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.UserTokenJpaEntity;
import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.repository.UserTokenJpaRepository;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserTokenPersistenceAdapterTest {

  private static final UUID USER_UUID = UUID.fromString(CUSTOMER_ID);
  private static final String CODE_HASH = "hashed-code";
  private final UserTokenPersistenceMapper mapper = new UserTokenPersistenceMapper() {};
  @Mock private UserTokenJpaRepository jpaRepository;
  private UserTokenPersistenceAdapter adapter;

  @BeforeEach
  void setUp() {
    adapter = new UserTokenPersistenceAdapter(jpaRepository, mapper);
  }

  @Test
  @DisplayName("Should persist the token and return what the database stored")
  void shouldSaveToken() {
    // given
    when(jpaRepository.save(any(UserTokenJpaEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    UserToken revoked =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.ACCOUNT_ACTIVATION).revoke();

    // when
    UserToken saved = adapter.save(revoked);

    // then
    assertThat(saved.getTokenStatus()).isEqualTo(TokenStatus.REVOKED);
    assertThat(saved.getCodeHash()).isEqualTo(CODE_HASH);
  }

  @Test
  @DisplayName("Should find the latest token of the user for the purpose")
  void shouldFindLatestByUserAndType() {
    // given
    when(jpaRepository.findFirstByUserIdAndTokenTypeOrderByCreatedAtDesc(
            USER_UUID, TokenType.PASSWORD_RESET))
        .thenReturn(Optional.of(entity(TokenType.PASSWORD_RESET, TokenStatus.ACTIVE)));

    // when
    Optional<UserToken> found =
        adapter.findLatestByUserIdAndType(CUSTOMER_ID, TokenType.PASSWORD_RESET);

    // then
    assertThat(found).isPresent();
    assertThat(found.get().getType()).isEqualTo(TokenType.PASSWORD_RESET);
  }

  @Test
  @DisplayName("Should look for the active token of the user using the locking query")
  void shouldFindActiveTokenWithLock() {
    // given
    when(jpaRepository.findByUserIdAndTokenStatusForUpdate(USER_UUID, TokenStatus.ACTIVE))
        .thenReturn(Optional.of(entity(TokenType.ACCOUNT_ACTIVATION, TokenStatus.ACTIVE)));

    // when
    Optional<UserToken> found = adapter.findActiveByUserId(CUSTOMER_ID);

    // then
    assertThat(found).isPresent();
    assertThat(found.get().getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
  }

  @Test
  @DisplayName("Should look a token up by hash considering only tokens still valid right now")
  void shouldFindActiveTokenByHashAtTheCurrentInstant() {
    // given
    when(jpaRepository.findActiveByTokenHash(
            eq(CODE_HASH), eq(TokenType.ACCOUNT_ACTIVATION), any(Instant.class)))
        .thenReturn(Optional.of(entity(TokenType.ACCOUNT_ACTIVATION, TokenStatus.ACTIVE)));
    Instant before = Instant.now();

    // when
    Optional<UserToken> found =
        adapter.findActiveByTokenHash(CODE_HASH, TokenType.ACCOUNT_ACTIVATION);

    // then
    ArgumentCaptor<Instant> now = ArgumentCaptor.forClass(Instant.class);
    verify(jpaRepository)
        .findActiveByTokenHash(eq(CODE_HASH), eq(TokenType.ACCOUNT_ACTIVATION), now.capture());
    assertThat(now.getValue()).isBetween(before, Instant.now());
    assertThat(found).isPresent();
  }

  @Test
  @DisplayName("Should answer empty when no active token matches the hash")
  void shouldAnswerEmptyWhenNoTokenMatches() {
    // given
    when(jpaRepository.findActiveByTokenHash(
            eq("unknown"), eq(TokenType.ACCOUNT_ACTIVATION), any(Instant.class)))
        .thenReturn(Optional.empty());

    // then
    assertThat(adapter.findActiveByTokenHash("unknown", TokenType.ACCOUNT_ACTIVATION)).isEmpty();
  }

  @Test
  @DisplayName("Should flush pending changes to the database")
  void shouldFlush() {
    // when
    adapter.flush();

    // then
    verify(jpaRepository).flush();
  }

  private UserTokenJpaEntity entity(TokenType type, TokenStatus status) {
    return mapper.toEntity(
        IdentityFixtures.token(
            CUSTOMER_ID,
            CODE_HASH,
            type,
            status,
            0,
            java.time.Duration.ofMinutes(10),
            java.time.Duration.ofMinutes(5)));
  }
}
