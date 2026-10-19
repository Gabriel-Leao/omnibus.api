package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.usecase.VerifyPasswordResetUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.VerificationAttemptsExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.JwtTokenIssuerPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles verification of password reset OTPs and issuance of reset tokens.
 */
@Service
@RequiredArgsConstructor
public class VerifyPasswordResetService implements VerifyPasswordResetUseCase {

  private final OtpVerifier otpVerifier;
  private final JwtTokenIssuerPort tokenIssuer;

  /**
   * Verifies a password reset OTP and issues a password reset token.
   *
   * @param email the customer's email address
   * @param code  the submitted verification code
   * @return a password reset token
   */
  @Override
  @Transactional(
      noRollbackFor = {
        InvalidVerificationCodeException.class,
        VerificationAttemptsExceededException.class
      })
  public String execute(String email, String code) {

    var customer = otpVerifier.verify(email, code, TokenType.PASSWORD_RESET);

    return tokenIssuer.issuePasswordResetToken(customer.getId());
  }
}
