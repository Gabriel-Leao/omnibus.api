package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.VerificationAttemptsExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Verifica códigos OTP e marca tokens válidos como utilizados.
 */
@Service
@RequiredArgsConstructor
public class OtpVerifier {

  private final CustomerRepositoryPort customerRepository;
  private final UserTokenRepositoryPort userTokenRepository;
  private final OtpGeneratorPort otpGenerator;

  /**
   * Verifica um código de uso único enviado por um cliente e, quando correto, marca o token como
   * utilizado.
   *
   * <p>O cliente deve existir e estar elegível para a finalidade informada, e o token mais recente
   * para essa finalidade deve continuar utilizável. Um código errado registra uma tentativa com
   * falha no token, que é revogado ao atingir o limite máximo.
   *
   * <p>Cliente desconhecido, cliente inelegível e token ausente lançam a mesma {@link
   * InvalidVerificationCodeException}, evitando revelar se a conta existe.
   *
   * @param email         endereço de e-mail do cliente
   * @param submittedCode código em texto claro enviado pelo cliente
   * @param tokenType     finalidade para a qual o código foi emitido
   * @return o cliente titular do token verificado
   * @throws InvalidVerificationCodeException quando cliente, token ou código não são válidos
   * @throws VerificationAttemptsExceededException quando o token esgotou as tentativas permitidas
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

    boolean matches =
        MessageDigest.isEqual(
            otpGenerator.hash(submittedCode).getBytes(StandardCharsets.UTF_8),
            token.getCodeHash().getBytes(StandardCharsets.UTF_8));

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
