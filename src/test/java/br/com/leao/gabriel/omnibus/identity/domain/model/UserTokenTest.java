package br.com.leao.gabriel.omnibus.identity.domain.model;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.token;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class UserTokenTest {

  private static final String CODE_HASH = "hashed-code";
  private static final String TARGET_EMAIL = "new@example.com";
  private static final Duration FIFTEEN_MINUTES = Duration.ofMinutes(15);

  @ParameterizedTest(name = "type {0}")
  @DisplayName("Should issue an active token with no attempts, no use and no revocation")
  @EnumSource(value = TokenType.class, names = "EMAIL_CHANGE", mode = EnumSource.Mode.EXCLUDE)
  void shouldIssueActiveToken(TokenType type) {
    // given
    Instant expiresAt = Instant.now().plus(FIFTEEN_MINUTES);
    Instant before = Instant.now();

    // when
    UserToken issued = UserToken.issue(CUSTOMER_ID, CODE_HASH, type, expiresAt);

    // then
    assertThat(issued.getId()).isNull();
    assertThat(issued.getUserId()).isEqualTo(CUSTOMER_ID);
    assertThat(issued.getCodeHash()).isEqualTo(CODE_HASH);
    assertThat(issued.getType()).isEqualTo(type);
    assertThat(issued.getTargetEmail()).isNull();
    assertThat(issued.getAttempts()).isZero();
    assertThat(issued.getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
    assertThat(issued.getExpiresAt()).isEqualTo(expiresAt);
    assertThat(issued.getCreatedAt()).isBetween(before, Instant.now());
    assertThat(issued.getUsedAt()).isNull();
    assertThat(issued.getRevokedAt()).isNull();
    assertThat(issued.isUsable()).isTrue();
  }

  @Test
  @DisplayName("Should not issue an email change token through the generic factory")
  void shouldRejectEmailChangeThroughGenericFactory() {
    // given
    Instant expiresAt = Instant.now().plus(FIFTEEN_MINUTES);

    // when / then
    assertThatThrownBy(
            () -> UserToken.issue(CUSTOMER_ID, CODE_HASH, TokenType.EMAIL_CHANGE, expiresAt))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  @DisplayName("Should issue an email change token carrying the address being confirmed")
  void shouldIssueEmailChangeTokenWithTargetEmail() {
    // when
    UserToken issued =
        UserToken.issueForEmailChange(
            CUSTOMER_ID, CODE_HASH, TARGET_EMAIL, Instant.now().plus(FIFTEEN_MINUTES));

    // then
    assertThat(issued.getType()).isEqualTo(TokenType.EMAIL_CHANGE);
    assertThat(issued.getTargetEmail()).isEqualTo(TARGET_EMAIL);
    assertThat(issued.isUsable()).isTrue();
  }

  @Test
  @DisplayName("Should not issue an email change token without the target address")
  void shouldRejectEmailChangeTokenWithoutTargetEmail() {
    // given
    Instant expiresAt = Instant.now().plus(FIFTEEN_MINUTES);

    // when / then
    assertThatThrownBy(() -> UserToken.issueForEmailChange(CUSTOMER_ID, CODE_HASH, null, expiresAt))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should reject a token without owner")
  void shouldRejectTokenWithoutUser() {
    // given
    Instant expiresAt = Instant.now().plus(FIFTEEN_MINUTES);

    // when / then
    assertThatThrownBy(
            () -> UserToken.issue(null, CODE_HASH, TokenType.ACCOUNT_ACTIVATION, expiresAt))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should reject a token without code hash")
  void shouldRejectTokenWithoutCodeHash() {
    // given
    Instant expiresAt = Instant.now().plus(FIFTEEN_MINUTES);

    // when / then
    assertThatThrownBy(
            () -> UserToken.issue(CUSTOMER_ID, null, TokenType.ACCOUNT_ACTIVATION, expiresAt))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should reject a token without expiration")
  void shouldRejectTokenWithoutExpiration() {
    // when / then
    assertThatThrownBy(
            () -> UserToken.issue(CUSTOMER_ID, CODE_HASH, TokenType.ACCOUNT_ACTIVATION, null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should require id and creation date when reconstructing a persisted token")
  void shouldRequireIdAndCreationDateWhenReconstructing() {
    // given
    Instant now = Instant.now();

    // when / then
    assertThatThrownBy(
            () ->
                UserToken.reconstruct(
                    null,
                    CUSTOMER_ID,
                    CODE_HASH,
                    TokenType.ACCOUNT_ACTIVATION,
                    null,
                    0,
                    TokenStatus.ACTIVE,
                    now.plusSeconds(60),
                    now,
                    null,
                    null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(
            () ->
                UserToken.reconstruct(
                    1L,
                    CUSTOMER_ID,
                    CODE_HASH,
                    TokenType.ACCOUNT_ACTIVATION,
                    null,
                    0,
                    TokenStatus.ACTIVE,
                    now.plusSeconds(60),
                    null,
                    null,
                    null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should allow exactly three verification attempts")
  void shouldAllowExactlyThreeAttempts() {
    // then
    assertThat(UserToken.MAX_ATTEMPTS).isEqualTo(3);
  }

  @Test
  @DisplayName("Should count a failed attempt and keep the token usable while attempts remain")
  void shouldCountFailedAttempt() {
    // given
    UserToken fresh =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.PASSWORD_RESET);

    // when
    UserToken afterFirst = fresh.registerFailedAttempt();
    UserToken afterSecond = afterFirst.registerFailedAttempt();

    // then
    assertThat(afterFirst.getAttempts()).isEqualTo(1);
    assertThat(afterFirst.getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
    assertThat(afterFirst.isUsable()).isTrue();
    assertThat(afterSecond.getAttempts()).isEqualTo(2);
    assertThat(afterSecond.getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
    assertThat(afterSecond.isUsable()).isTrue();
    assertThat(fresh.getAttempts()).isZero();
  }

  @Test
  @DisplayName("Should revoke the token on the third failed attempt")
  void shouldRevokeTokenOnThirdFailedAttempt() {
    // given
    UserToken twoFailures =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            2,
            FIFTEEN_MINUTES,
            Duration.ofMinutes(5));

    // when
    UserToken revoked = twoFailures.registerFailedAttempt();

    // then
    assertThat(revoked.getAttempts()).isEqualTo(3);
    assertThat(revoked.getTokenStatus()).isEqualTo(TokenStatus.REVOKED);
    assertThat(revoked.isRevoked()).isTrue();
    assertThat(revoked.isAttemptsExceeded()).isTrue();
    assertThat(revoked.isUsable()).isFalse();
  }

  @Test
  @DisplayName("Should record when the token was revoked after too many attempts")
  void shouldRecordRevocationDateWhenAttemptsAreExhausted() {
    // given
    UserToken twoFailures =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            2,
            FIFTEEN_MINUTES,
            Duration.ofMinutes(5));

    // when
    UserToken revoked = twoFailures.registerFailedAttempt();

    // then
    assertThat(revoked.getRevokedAt()).isNotNull();
  }

  @ParameterizedTest(name = "{0}")
  @DisplayName("Should not count attempts on a token that can no longer be used")
  @MethodSource("unusableTokens")
  void shouldRejectFailedAttemptOnUnusableToken(String description, UserToken unusable) {
    // when / then
    assertThatThrownBy(unusable::registerFailedAttempt)
        .isInstanceOf(InvalidVerificationCodeException.class);
  }

  @Test
  @DisplayName("Should mark an active token as used")
  void shouldMarkTokenAsUsed() {
    // given
    UserToken active =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.ACCOUNT_ACTIVATION);
    Instant before = Instant.now();

    // when
    UserToken used = active.markUsed();

    // then
    assertThat(used.getTokenStatus()).isEqualTo(TokenStatus.USED);
    assertThat(used.isUsed()).isTrue();
    assertThat(used.getUsedAt()).isBetween(before, Instant.now());
    assertThat(used.isUsable()).isFalse();
    assertThat(active.isUsed()).isFalse();
  }

  @Test
  @DisplayName("Should accept the right code after earlier failed attempts")
  void shouldAllowUseAfterFailedAttempts() {
    // given
    UserToken oneFailure =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.ACCOUNT_ACTIVATION)
            .registerFailedAttempt();

    // when
    UserToken used = oneFailure.markUsed();

    // then
    assertThat(used.isUsed()).isTrue();
  }

  @ParameterizedTest(name = "{0}")
  @DisplayName("Should not use a token that can no longer be used")
  @MethodSource("unusableTokens")
  void shouldRejectUseOfUnusableToken(String description, UserToken unusable) {
    // when / then
    assertThatThrownBy(unusable::markUsed).isInstanceOf(InvalidVerificationCodeException.class);
  }

  @Test
  @DisplayName("Should not allow a token to be used twice")
  void shouldNotAllowSecondUse() {
    // given
    UserToken used =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.ACCOUNT_ACTIVATION)
            .markUsed();

    // when / then
    assertThatThrownBy(used::markUsed).isInstanceOf(InvalidVerificationCodeException.class);
  }

  @Test
  @DisplayName("Should revoke an active token and record when")
  void shouldRevokeToken() {
    // given
    UserToken active =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.PASSWORD_RESET);
    Instant before = Instant.now();

    // when
    UserToken revoked = active.revoke();

    // then
    assertThat(revoked.getTokenStatus()).isEqualTo(TokenStatus.REVOKED);
    assertThat(revoked.isRevoked()).isTrue();
    assertThat(revoked.getRevokedAt()).isBetween(before, Instant.now());
    assertThat(revoked.isUsable()).isFalse();
    assertThat(active.isRevoked()).isFalse();
  }

  @Test
  @DisplayName("Should keep the original revocation date when revoking twice")
  void shouldBeIdempotentWhenRevokingTwice() {
    // given
    UserToken revoked =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.PASSWORD_RESET).revoke();

    // when
    UserToken revokedAgain = revoked.revoke();

    // then
    assertThat(revokedAgain).isSameAs(revoked);
  }

  @Test
  @DisplayName("Should expire an active token whose time has elapsed")
  void shouldExpireTokenWhenTimeElapsed() {
    // given
    UserToken elapsed =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            0,
            Duration.ofSeconds(-1),
            Duration.ofMinutes(16));

    // when
    UserToken expired = elapsed.expire();

    // then
    assertThat(expired.getTokenStatus()).isEqualTo(TokenStatus.EXPIRED);
    assertThat(expired.isExpired()).isTrue();
    assertThat(expired.isUsable()).isFalse();
  }

  @Test
  @DisplayName("Should not expire a token that is still within its lifetime")
  void shouldNotExpireTokenBeforeTime() {
    // given
    UserToken active =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.ACCOUNT_ACTIVATION);

    // when
    UserToken result = active.expire();

    // then
    assertThat(result).isSameAs(active);
    assertThat(result.getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
  }

  @Test
  @DisplayName("Should not turn a used token into an expired one")
  void shouldNotExpireUsedToken() {
    // given
    UserToken used =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.USED,
            1,
            Duration.ofSeconds(-1),
            Duration.ofMinutes(16));

    // when
    UserToken result = used.expire();

    // then
    assertThat(result.getTokenStatus()).isEqualTo(TokenStatus.USED);
  }

  @Test
  @DisplayName("Should treat a token as expired by time even if its status is still ACTIVE")
  void shouldBeExpiredByTimeWithoutExpirationJob() {
    // given
    UserToken elapsed =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            0,
            Duration.ofSeconds(-1),
            Duration.ofMinutes(16));

    // then
    assertThat(elapsed.getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
    assertThat(elapsed.isExpired()).isTrue();
    assertThat(elapsed.isUsable()).isFalse();
  }

  @Test
  @DisplayName("Should not consider a token expired before its expiration time")
  void shouldNotBeExpiredBeforeExpirationTime() {
    // given
    UserToken active =
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.ACCOUNT_ACTIVATION);

    // then
    assertThat(active.isExpired()).isFalse();
  }

  @Test
  @DisplayName("Should report attempts exceeded only when the limit is reached")
  void shouldReportAttemptsExceededAtTheLimit() {
    // given
    UserToken twoAttempts =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            2,
            FIFTEEN_MINUTES,
            Duration.ofMinutes(5));
    UserToken threeAttempts =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            3,
            FIFTEEN_MINUTES,
            Duration.ofMinutes(5));

    // then
    assertThat(twoAttempts.isAttemptsExceeded()).isFalse();
    assertThat(threeAttempts.isAttemptsExceeded()).isTrue();
  }

  @Test
  @DisplayName("Should not allow resending a code before the cooldown has elapsed")
  void shouldNotAllowResendDuringCooldown() {
    // given
    UserToken recent =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            0,
            FIFTEEN_MINUTES,
            Duration.ofSeconds(UserToken.RESEND_COOLDOWN_SECONDS - 20));

    // then
    assertThat(recent.isResendAllowed()).isFalse();
  }

  @Test
  @DisplayName("Should allow resending a code once the cooldown has elapsed")
  void shouldAllowResendAfterCooldown() {
    // given
    UserToken old =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            0,
            FIFTEEN_MINUTES,
            Duration.ofSeconds(UserToken.RESEND_COOLDOWN_SECONDS + 5));

    // then
    assertThat(old.isResendAllowed()).isTrue();
  }

  @Test
  @DisplayName("Should wait one minute before resending a code")
  void shouldWaitOneMinuteBeforeResending() {
    // then
    assertThat(UserToken.RESEND_COOLDOWN_SECONDS).isEqualTo(60);
  }

  static Stream<Arguments> unusableTokens() {
    return Stream.of(
        Arguments.of(
            "expired",
            token(
                CUSTOMER_ID,
                CODE_HASH,
                TokenType.ACCOUNT_ACTIVATION,
                TokenStatus.ACTIVE,
                0,
                Duration.ofSeconds(-1),
                Duration.ofMinutes(16))),
        Arguments.of(
            "already used",
            token(
                CUSTOMER_ID,
                CODE_HASH,
                TokenType.ACCOUNT_ACTIVATION,
                TokenStatus.USED,
                1,
                FIFTEEN_MINUTES,
                Duration.ofMinutes(5))),
        Arguments.of(
            "revoked",
            token(
                CUSTOMER_ID,
                CODE_HASH,
                TokenType.ACCOUNT_ACTIVATION,
                TokenStatus.REVOKED,
                0,
                FIFTEEN_MINUTES,
                Duration.ofMinutes(5))),
        Arguments.of(
            "marked as expired",
            token(
                CUSTOMER_ID,
                CODE_HASH,
                TokenType.ACCOUNT_ACTIVATION,
                TokenStatus.EXPIRED,
                0,
                FIFTEEN_MINUTES,
                Duration.ofMinutes(5))),
        Arguments.of(
            "out of attempts",
            token(
                CUSTOMER_ID,
                CODE_HASH,
                TokenType.ACCOUNT_ACTIVATION,
                TokenStatus.ACTIVE,
                3,
                FIFTEEN_MINUTES,
                Duration.ofMinutes(5))));
  }
}
