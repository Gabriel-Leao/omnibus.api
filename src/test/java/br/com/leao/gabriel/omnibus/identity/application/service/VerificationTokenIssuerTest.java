package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.domain.exception.DailyTokenLimitExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.ActivationTokenGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpIssuanceRateLimiterPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VerificationTokenIssuerTest {

  private static final String CODE = "482913";
  private static final String CODE_HASH = "hash-of-482913";
  private static final String STAFF_TOKEN = "random-url-safe-staff-token";
  private static final String STAFF_TOKEN_HASH = "hash-of-staff-token";
  private static final String TARGET_EMAIL = "new@example.com";

  @Mock private OtpGeneratorPort otpGenerator;
  @Mock private ActivationTokenGeneratorPort activationTokenGenerator;
  @Mock private UserTokenRepositoryPort userTokenRepository;
  @Mock private OtpIssuanceRateLimiterPort rateLimiter;

  private VerificationTokenIssuer issuer;

  @BeforeEach
  void setUp() {
    issuer =
        new VerificationTokenIssuer(
            otpGenerator, activationTokenGenerator, userTokenRepository, rateLimiter);
  }

  @Test
  @DisplayName("Should return the plain code and store only its hash")
  void shouldStoreOnlyTheHashOfTheCode() {
    // given
    givenOtpIssuance(TokenType.ACCOUNT_ACTIVATION, 1L);

    // when
    String code = issuer.issue(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION);

    // then
    assertThat(code).isEqualTo(CODE);
    UserToken saved = capturedSavedTokens(1).get(0);
    assertThat(saved.getCodeHash()).isEqualTo(CODE_HASH);
    assertThat(saved.getCodeHash()).isNotEqualTo(CODE);
    assertThat(saved.getUserId()).isEqualTo(CUSTOMER_ID);
    assertThat(saved.getType()).isEqualTo(TokenType.ACCOUNT_ACTIVATION);
    assertThat(saved.getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
    assertThat(saved.getAttempts()).isZero();
    assertThat(saved.getTargetEmail()).isNull();
  }

  @Test
  @DisplayName("Should make a code valid for 15 minutes by default")
  void shouldExpireCodeAfterFifteenMinutes() {
    // given
    givenOtpIssuance(TokenType.PASSWORD_RESET, 1L);
    Instant before = Instant.now();

    // when
    issuer.issue(CUSTOMER_ID, TokenType.PASSWORD_RESET);

    // then
    UserToken saved = capturedSavedTokens(1).get(0);
    assertThat(saved.getExpiresAt())
        .isBetween(before.plus(Duration.ofMinutes(15)), Instant.now().plus(Duration.ofMinutes(15)));
  }

  @Test
  @DisplayName("Should honour a custom expiration time")
  void shouldHonourCustomExpiration() {
    // given
    givenOtpIssuance(TokenType.PASSWORD_RESET, 1L);
    Instant before = Instant.now();

    // when
    issuer.issue(CUSTOMER_ID, TokenType.PASSWORD_RESET, 30);

    // then
    UserToken saved = capturedSavedTokens(1).get(0);
    assertThat(saved.getExpiresAt())
        .isBetween(before.plus(Duration.ofMinutes(30)), Instant.now().plus(Duration.ofMinutes(30)));
  }

  @Test
  @DisplayName("Should count issuances per user and purpose")
  void shouldCountIssuancePerUserAndType() {
    // given
    givenOtpIssuance(TokenType.PASSWORD_RESET, 1L);

    // when
    issuer.issue(CUSTOMER_ID, TokenType.PASSWORD_RESET);

    // then
    verify(rateLimiter).incrementAndGet(CUSTOMER_ID, TokenType.PASSWORD_RESET);
  }

  @Test
  @DisplayName("Should revoke the previous active token before saving the new one")
  void shouldRevokePreviousActiveToken() {
    // given
    UserToken previous =
        IdentityFixtures.activeToken(CUSTOMER_ID, "old-hash", TokenType.ACCOUNT_ACTIVATION);
    when(rateLimiter.incrementAndGet(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION)).thenReturn(2L);
    when(userTokenRepository.findActiveByUserId(CUSTOMER_ID)).thenReturn(Optional.of(previous));
    when(otpGenerator.generateCode()).thenReturn(CODE);
    when(otpGenerator.hash(CODE)).thenReturn(CODE_HASH);

    // when
    issuer.issue(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION);

    // then
    InOrder order = inOrder(userTokenRepository);
    ArgumentCaptor<UserToken> saved = ArgumentCaptor.forClass(UserToken.class);
    order.verify(userTokenRepository).save(saved.capture());
    order.verify(userTokenRepository).flush();
    order.verify(userTokenRepository).save(saved.capture());
    List<UserToken> tokens = saved.getAllValues();
    assertThat(tokens.get(0).getCodeHash()).isEqualTo("old-hash");
    assertThat(tokens.get(0).getTokenStatus()).isEqualTo(TokenStatus.REVOKED);
    assertThat(tokens.get(1).getCodeHash()).isEqualTo(CODE_HASH);
    assertThat(tokens.get(1).getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
  }

  @Test
  @DisplayName("Should allow up to three codes per day")
  void shouldAllowThreeCodesPerDay() {
    // given
    givenOtpIssuance(TokenType.ACCOUNT_ACTIVATION, 3L);

    // when
    String code = issuer.issue(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION);

    // then
    assertThat(code).isEqualTo(CODE);
  }

  @Test
  @DisplayName("Should refuse the fourth code of the day without generating or saving anything")
  void shouldRefuseFourthCodeOfTheDay() {
    // given
    when(rateLimiter.incrementAndGet(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION)).thenReturn(4L);

    // when / then
    assertThatThrownBy(() -> issuer.issue(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(DailyTokenLimitExceededException.class);
    verifyNoInteractions(otpGenerator, activationTokenGenerator, userTokenRepository);
  }

  @Test
  @DisplayName("Should return empty without throwing or saving when tryIssue hits the daily limit")
  void shouldReturnEmptyWhenTryIssueHitsDailyLimit() {
    // given
    when(rateLimiter.incrementAndGet(CUSTOMER_ID, TokenType.PASSWORD_RESET)).thenReturn(4L);

    // when
    Optional<String> code = issuer.tryIssue(CUSTOMER_ID, TokenType.PASSWORD_RESET);

    // then
    assertThat(code).isEmpty();
    verifyNoInteractions(otpGenerator, activationTokenGenerator, userTokenRepository);
  }

  @Test
  @DisplayName("Should return the generated code when tryIssue is within the daily limit")
  void shouldReturnCodeWhenTryIssueWithinDailyLimit() {
    // given
    givenOtpIssuance(TokenType.PASSWORD_RESET, 1L);

    // when
    Optional<String> code = issuer.tryIssue(CUSTOMER_ID, TokenType.PASSWORD_RESET);

    // then
    assertThat(code).contains(CODE);
  }

  @Test
  @DisplayName("Should apply the same daily limit to staff activation tokens")
  void shouldApplyDailyLimitToStaffActivationToken() {
    // given
    when(rateLimiter.incrementAndGet(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION)).thenReturn(4L);

    // when / then
    assertThatThrownBy(() -> issuer.issueStaffActivationToken(CUSTOMER_ID))
        .isInstanceOf(DailyTokenLimitExceededException.class);
    verifyNoInteractions(activationTokenGenerator, userTokenRepository);
  }

  @Test
  @DisplayName("Should issue a long random token valid for 48 hours to new staff members")
  void shouldIssueStaffActivationToken() {
    // given
    when(rateLimiter.incrementAndGet(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION)).thenReturn(1L);
    when(userTokenRepository.findActiveByUserId(CUSTOMER_ID)).thenReturn(Optional.empty());
    when(activationTokenGenerator.generateToken()).thenReturn(STAFF_TOKEN);
    when(activationTokenGenerator.hash(STAFF_TOKEN)).thenReturn(STAFF_TOKEN_HASH);
    Instant before = Instant.now();

    // when
    String token = issuer.issueStaffActivationToken(CUSTOMER_ID);

    // then
    assertThat(token).isEqualTo(STAFF_TOKEN);
    UserToken saved = capturedSavedTokens(1).get(0);
    assertThat(saved.getCodeHash()).isEqualTo(STAFF_TOKEN_HASH);
    assertThat(saved.getType()).isEqualTo(TokenType.ACCOUNT_ACTIVATION);
    assertThat(saved.getExpiresAt())
        .isBetween(before.plus(Duration.ofHours(48)), Instant.now().plus(Duration.ofHours(48)));
    verifyNoInteractions(otpGenerator);
  }

  @Test
  @DisplayName("Should issue an email change code that carries the address being confirmed")
  void shouldIssueEmailChangeCode() {
    // given
    givenOtpIssuance(TokenType.EMAIL_CHANGE, 1L);

    // when
    String code = issuer.issueForEmailChange(CUSTOMER_ID, TARGET_EMAIL);

    // then
    assertThat(code).isEqualTo(CODE);
    UserToken saved = capturedSavedTokens(1).get(0);
    assertThat(saved.getType()).isEqualTo(TokenType.EMAIL_CHANGE);
    assertThat(saved.getTargetEmail()).isEqualTo(TARGET_EMAIL);
    verify(rateLimiter).incrementAndGet(CUSTOMER_ID, TokenType.EMAIL_CHANGE);
  }

  @Test
  @DisplayName("Should not save any token when none could be generated")
  void shouldNotSaveWhenGenerationFails() {
    // given
    when(rateLimiter.incrementAndGet(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION)).thenReturn(1L);
    when(userTokenRepository.findActiveByUserId(CUSTOMER_ID)).thenReturn(Optional.empty());
    when(otpGenerator.generateCode()).thenThrow(new IllegalStateException("entropy unavailable"));

    // when / then
    assertThatThrownBy(() -> issuer.issue(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(IllegalStateException.class);
    verify(userTokenRepository, never()).save(any());
  }

  private void givenOtpIssuance(TokenType type, long issuanceCount) {
    when(rateLimiter.incrementAndGet(CUSTOMER_ID, type)).thenReturn(issuanceCount);
    when(userTokenRepository.findActiveByUserId(CUSTOMER_ID)).thenReturn(Optional.empty());
    when(otpGenerator.generateCode()).thenReturn(CODE);
    when(otpGenerator.hash(CODE)).thenReturn(CODE_HASH);
  }

  private List<UserToken> capturedSavedTokens(int expectedSaves) {
    ArgumentCaptor<UserToken> saved = ArgumentCaptor.forClass(UserToken.class);
    verify(userTokenRepository, times(expectedSaves)).save(saved.capture());
    return saved.getAllValues();
  }
}
