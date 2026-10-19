package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.activeCustomer;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.pendingCustomer;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.token;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.VerificationAttemptsExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OtpVerifierTest {

  private static final String CODE = "482913";
  private static final String WRONG_CODE = "000000";
  private static final String CODE_HASH = "hash-of-482913";
  private static final String WRONG_CODE_HASH = "hash-of-000000";
  private static final String GENERIC_MESSAGE = "Invalid or expired verification code";

  @Mock private CustomerRepositoryPort customerRepository;
  @Mock private UserTokenRepositoryPort userTokenRepository;
  @Mock private OtpGeneratorPort otpGenerator;

  private OtpVerifier verifier;

  @BeforeEach
  void setUp() {
    verifier = new OtpVerifier(customerRepository, userTokenRepository, otpGenerator);
  }

  @Test
  @DisplayName("Should return the customer and consume the token when the code matches")
  void shouldVerifyMatchingCode() {
    // given
    Customer customer = pendingCustomer();
    givenCustomer(customer);
    givenLatestToken(
        TokenType.ACCOUNT_ACTIVATION,
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.ACCOUNT_ACTIVATION));
    when(otpGenerator.hash(CODE)).thenReturn(CODE_HASH);

    // when
    Customer verified = verifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION);

    // then
    assertThat(verified).isSameAs(customer);
    UserToken saved = capturedSavedToken();
    assertThat(saved.getTokenStatus()).isEqualTo(TokenStatus.USED);
    assertThat(saved.getUsedAt()).isNotNull();
  }

  @Test
  @DisplayName("Should look up the latest token of the customer for the requested purpose")
  void shouldLookUpLatestTokenForThePurpose() {
    // given
    givenCustomer(activeCustomer());
    givenLatestToken(
        TokenType.PASSWORD_RESET,
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.PASSWORD_RESET));
    when(otpGenerator.hash(CODE)).thenReturn(CODE_HASH);

    // when
    verifier.verify(CUSTOMER_EMAIL, CODE, TokenType.PASSWORD_RESET);

    // then
    verify(userTokenRepository).findLatestByUserIdAndType(CUSTOMER_ID, TokenType.PASSWORD_RESET);
  }

  @Test
  @DisplayName("Should still accept the right code after an earlier wrong attempt")
  void shouldAcceptRightCodeAfterWrongAttempt() {
    // given
    givenCustomer(pendingCustomer());
    UserToken oneFailure =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            1,
            Duration.ofMinutes(10),
            Duration.ofMinutes(5));
    givenLatestToken(TokenType.ACCOUNT_ACTIVATION, oneFailure);
    when(otpGenerator.hash(CODE)).thenReturn(CODE_HASH);

    // when
    Customer verified = verifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION);

    // then
    assertThat(verified).isNotNull();
    assertThat(capturedSavedToken().getTokenStatus()).isEqualTo(TokenStatus.USED);
  }

  @Test
  @DisplayName("Should count a failed attempt and keep the token active after a wrong code")
  void shouldCountFailedAttemptForWrongCode() {
    // given
    givenCustomer(pendingCustomer());
    givenLatestToken(
        TokenType.ACCOUNT_ACTIVATION,
        IdentityFixtures.activeToken(CUSTOMER_ID, CODE_HASH, TokenType.ACCOUNT_ACTIVATION));
    when(otpGenerator.hash(WRONG_CODE)).thenReturn(WRONG_CODE_HASH);

    // when / then
    assertThatThrownBy(
            () -> verifier.verify(CUSTOMER_EMAIL, WRONG_CODE, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(InvalidVerificationCodeException.class)
        .hasMessage(GENERIC_MESSAGE);
    UserToken saved = capturedSavedToken();
    assertThat(saved.getAttempts()).isEqualTo(1);
    assertThat(saved.getTokenStatus()).isEqualTo(TokenStatus.ACTIVE);
  }

  @Test
  @DisplayName("Should revoke the token and report exhausted attempts on the third wrong code")
  void shouldRevokeTokenOnThirdWrongCode() {
    // given
    givenCustomer(pendingCustomer());
    UserToken twoFailures =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            2,
            Duration.ofMinutes(10),
            Duration.ofMinutes(5));
    givenLatestToken(TokenType.ACCOUNT_ACTIVATION, twoFailures);
    when(otpGenerator.hash(WRONG_CODE)).thenReturn(WRONG_CODE_HASH);

    // when / then
    assertThatThrownBy(
            () -> verifier.verify(CUSTOMER_EMAIL, WRONG_CODE, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(VerificationAttemptsExceededException.class);
    UserToken saved = capturedSavedToken();
    assertThat(saved.getAttempts()).isEqualTo(3);
    assertThat(saved.getTokenStatus()).isEqualTo(TokenStatus.REVOKED);
  }

  @Test
  @DisplayName("Should refuse even the right code once the token ran out of attempts")
  void shouldRefuseRightCodeAfterAttemptsAreExhausted() {
    // given
    givenCustomer(pendingCustomer());
    UserToken revoked =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.REVOKED,
            3,
            Duration.ofMinutes(10),
            Duration.ofMinutes(5));
    givenLatestToken(TokenType.ACCOUNT_ACTIVATION, revoked);

    // when / then
    assertThatThrownBy(() -> verifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(VerificationAttemptsExceededException.class);
    verifyNoInteractions(otpGenerator);
    verify(userTokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should reject an expired token without counting an attempt")
  void shouldRejectExpiredToken() {
    // given
    givenCustomer(pendingCustomer());
    UserToken expired =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.ACTIVE,
            0,
            Duration.ofSeconds(-1),
            Duration.ofMinutes(16));
    givenLatestToken(TokenType.ACCOUNT_ACTIVATION, expired);

    // when / then
    assertThatThrownBy(() -> verifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(InvalidVerificationCodeException.class)
        .hasMessage(GENERIC_MESSAGE);
    verifyNoInteractions(otpGenerator);
    verify(userTokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should reject a token that was already used")
  void shouldRejectAlreadyUsedToken() {
    // given
    givenCustomer(pendingCustomer());
    UserToken used =
        token(
            CUSTOMER_ID,
            CODE_HASH,
            TokenType.ACCOUNT_ACTIVATION,
            TokenStatus.USED,
            1,
            Duration.ofMinutes(10),
            Duration.ofMinutes(5));
    givenLatestToken(TokenType.ACCOUNT_ACTIVATION, used);

    // when / then
    assertThatThrownBy(() -> verifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(InvalidVerificationCodeException.class);
    verify(userTokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should answer the same way when the email is unknown")
  void shouldNotRevealUnknownEmail() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL)).thenReturn(Optional.empty());

    // when / then
    assertThatThrownBy(() -> verifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(InvalidVerificationCodeException.class)
        .hasMessage(GENERIC_MESSAGE);
    verifyNoInteractions(userTokenRepository, otpGenerator);
  }

  @Test
  @DisplayName("Should answer the same way when the customer cannot use a code of that purpose")
  void shouldNotRevealIneligibleCustomer() {
    // given
    givenCustomer(activeCustomer());

    // when / then
    assertThatThrownBy(() -> verifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(InvalidVerificationCodeException.class)
        .hasMessage(GENERIC_MESSAGE);
    verifyNoInteractions(userTokenRepository, otpGenerator);
  }

  @Test
  @DisplayName("Should answer the same way when no code was ever issued")
  void shouldNotRevealMissingToken() {
    // given
    givenCustomer(pendingCustomer());
    when(userTokenRepository.findLatestByUserIdAndType(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION))
        .thenReturn(Optional.empty());

    // when / then
    assertThatThrownBy(() -> verifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(InvalidVerificationCodeException.class)
        .hasMessage(GENERIC_MESSAGE);
    verifyNoInteractions(otpGenerator);
  }

  private void givenCustomer(Customer customer) {
    when(customerRepository.findByEmail(CUSTOMER_EMAIL)).thenReturn(Optional.of(customer));
  }

  private void givenLatestToken(TokenType type, UserToken token) {
    when(userTokenRepository.findLatestByUserIdAndType(CUSTOMER_ID, type))
        .thenReturn(Optional.of(token));
  }

  private UserToken capturedSavedToken() {
    ArgumentCaptor<UserToken> saved = ArgumentCaptor.forClass(UserToken.class);
    verify(userTokenRepository).save(saved.capture());
    return saved.getValue();
  }
}
