package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.usecase.SendOtpUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.event.OtpIssuedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trata solicitações de envio de OTPs de verificação para clientes.
 */
@Service
@RequiredArgsConstructor
public class SendOtpService implements SendOtpUseCase {

  private final CustomerRepositoryPort customerRepositoryPort;
  private final VerificationTokenIssuer verificationTokenIssuer;
  private final ApplicationEventPublisher eventPublisher;
  private final UserTokenRepositoryPort userTokenRepository;

  /**
   * Envia um OTP de verificação quando o cliente é elegível, o cooldown de reenvio já decorreu e o
   * limite diário de emissões não foi excedido.
   *
   * <p>Todos os cenários sem envio (e-mail desconhecido, status inelegível, cooldown ativo ou
   * limite diário esgotado) retornam silenciosamente para impedir enumeração de contas nos
   * endpoints públicos.
   *
   * @param email     endereço de e-mail do cliente
   * @param tokenType finalidade do OTP
   */
  @Override
  @Transactional
  public void execute(String email, TokenType tokenType) {
    var customerOptional = customerRepositoryPort.findByEmail(email);

    if (customerOptional.isEmpty()) {
      return;
    }

    var customer = customerOptional.get();

    if (!customer.canUseOtp(tokenType)) {
      return;
    }

    var token =
        userTokenRepository.findLatestByUserIdAndType(customer.getId(), tokenType).orElse(null);

    if (token != null && !token.isResendAllowed()) {
      return;
    }

    var otp = verificationTokenIssuer.tryIssue(customer.getId(), tokenType);
    if (otp.isEmpty()) {
      return;
    }

    eventPublisher.publishEvent(
        new OtpIssuedEvent(
            customer.getEmail(),
            customer.getName(),
            otp.get(),
            tokenType.getEmailSubject(),
            tokenType.getEmailTag()));
  }
}
