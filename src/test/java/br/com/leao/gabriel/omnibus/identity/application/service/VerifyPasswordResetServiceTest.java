package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.activeCustomer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.VerificationAttemptsExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.JwtTokenIssuerPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
class VerifyPasswordResetServiceTest {

  private static final String CODE = "482913";
  private static final String RESET_TOKEN = "signed-reset-token";

  @Mock private OtpVerifier otpVerifier;
  @Mock private JwtTokenIssuerPort tokenIssuer;

  private VerifyPasswordResetService service;

  @BeforeEach
  void setUp() {
    service = new VerifyPasswordResetService(otpVerifier, tokenIssuer);
  }

  @Test
  @DisplayName("Should verify the code against the password reset purpose")
  void shouldVerifyCodeForPasswordReset() {
    // given
    givenVerifiedCustomer();

    // when
    service.execute(CUSTOMER_EMAIL, CODE);

    // then
    verify(otpVerifier).verify(CUSTOMER_EMAIL, CODE, TokenType.PASSWORD_RESET);
  }

  @Test
  @DisplayName("Should issue a password reset token for the customer that owns the code")
  void shouldIssueResetTokenForVerifiedCustomer() {
    // given
    givenVerifiedCustomer();

    // when
    String token = service.execute(CUSTOMER_EMAIL, CODE);

    // then
    assertThat(token).isEqualTo(RESET_TOKEN);
    verify(tokenIssuer).issuePasswordResetToken(CUSTOMER_ID);
  }

  @Test
  @DisplayName("Should not issue a reset token when the code is invalid")
  void shouldNotIssueTokenWhenCodeIsInvalid() {
    // given
    when(otpVerifier.verify(CUSTOMER_EMAIL, CODE, TokenType.PASSWORD_RESET))
        .thenThrow(new InvalidVerificationCodeException());

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_EMAIL, CODE))
        .isInstanceOf(InvalidVerificationCodeException.class);
    verifyNoInteractions(tokenIssuer);
  }

  @Test
  @DisplayName("Should not issue a reset token when attempts are exhausted")
  void shouldNotIssueTokenWhenAttemptsAreExhausted() {
    // given
    when(otpVerifier.verify(CUSTOMER_EMAIL, CODE, TokenType.PASSWORD_RESET))
        .thenThrow(new VerificationAttemptsExceededException());

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_EMAIL, CODE))
        .isInstanceOf(VerificationAttemptsExceededException.class);
    verifyNoInteractions(tokenIssuer);
  }

  @Test
  @DisplayName("Should keep failed attempts counted even when the last attempt is rejected")
  void shouldNotRollBackFailedAttempts() throws NoSuchMethodException {
    // when
    Transactional transactional =
        VerifyPasswordResetService.class
            .getMethod("execute", String.class, String.class)
            .getAnnotation(Transactional.class);

    // then
    assertThat(transactional.noRollbackFor())
        .contains(
            InvalidVerificationCodeException.class, VerificationAttemptsExceededException.class);
  }

  private void givenVerifiedCustomer() {
    when(otpVerifier.verify(CUSTOMER_EMAIL, CODE, TokenType.PASSWORD_RESET))
        .thenReturn(activeCustomer());
    when(tokenIssuer.issuePasswordResetToken(CUSTOMER_ID)).thenReturn(RESET_TOKEN);
  }
}
