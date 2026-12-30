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
 * Trata a verificação de OTPs de redefinição de senha e a emissão de tokens de reset.
 */
@Service
@RequiredArgsConstructor
public class VerifyPasswordResetService implements VerifyPasswordResetUseCase {

  private final OtpVerifier otpVerifier;
  private final JwtTokenIssuerPort tokenIssuer;

  /**
   * Verifica um OTP de redefinição de senha e emite um token de redefinição.
   *
   * @param email endereço de e-mail do cliente
   * @param code  código de verificação informado
   * @return um token de redefinição de senha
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
