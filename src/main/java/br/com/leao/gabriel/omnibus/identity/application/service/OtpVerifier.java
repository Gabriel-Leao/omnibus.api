package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.VerificationAttemptsExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Verifies OTP codes and marks valid tokens as used.
 */
@Service
@RequiredArgsConstructor
public class OtpVerifier {

  private final CustomerRepositoryPort customerRepository;
  private final UserTokenRepositoryPort userTokenRepository;
  private final OtpGeneratorPort otpGenerator;

  /**
   * Verifies a one-time code submitted by a customer and, when it is correct, marks the token as
   * used.
   *
   * <p>The customer must exist and be allowed to use a code for the given purpose, and the latest
   * token issued for that purpose must still be usable. A wrong code registers a failed attempt on
   * the token, which is revoked once the maximum number of attempts is reached.
   *
   * <p>An unknown customer, an ineligible customer and a missing token all raise the same {@link
   * InvalidVerificationCodeException}, so that the outcome does not reveal whether an account
   * exists.
   *
   * @param email         the customer's email address
   * @param submittedCode the plain-text code submitted by the customer
   * @param tokenType     the purpose the code was issued for
   * @return the customer that owns the verified token
   * @throws InvalidVerificationCodeException when the customer, the token or the code is not valid
   * @throws VerificationAttemptsExceededException when the token has used up its allowed attempts
   */
  public Customer verify(String email, String submittedCode, TokenType tokenType) {

    Customer customer =
        customerRepository.findByEmail(email).orElseThrow(InvalidVerificationCodeException::new);

    if (!customer.canUseOtp(tokenType)) {
      throw new InvalidVerificationCodeException();
    }

    UserToken token =
        userTokenRepository
            .findLatestByUserIdAndType(customer.getId(), tokenType)
            .orElseThrow(InvalidVerificationCodeException::new);

    if (!token.isUsable()) {
      throw token.isAttemptsExceeded()
          ? new VerificationAttemptsExceededException()
          : new InvalidVerificationCodeException();
    }

    boolean matches = otpGenerator.hash(submittedCode).equals(token.getCodeHash());

    if (!matches) {
      var updatedToken = token.registerFailedAttempt();
      userTokenRepository.save(updatedToken);

      throw updatedToken.isAttemptsExceeded()
          ? new VerificationAttemptsExceededException()
          : new InvalidVerificationCodeException();
    }

    userTokenRepository.save(token.markUsed());

    return customer;
  }
}
