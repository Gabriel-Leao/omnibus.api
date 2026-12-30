package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.usecase.ResetPasswordUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.exception.CustomerNotFoundException;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import br.com.leao.gabriel.omnibus.identity.event.PasswordResetCompletedEvent;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Trata operações de redefinição de senha após a verificação de um token de reset válido.
 */
@Service
@RequiredArgsConstructor
public class ResetPasswordService implements ResetPasswordUseCase {

  private final CustomerRepositoryPort customerRepository;
  private final PasswordEncoderPort passwordEncoder;
  private final ApplicationEventPublisher eventPublisher;

  /**
   * Altera a senha do cliente após uma solicitação válida de redefinição de senha.
   *
   * @param userId      identificador do cliente
   * @param newPassword nova senha em texto claro
   */
  @Override
  @Transactional
  public void execute(UUID userId, String newPassword) {
    var customer =
        customerRepository
            .findById(userId)
            .orElseThrow(() -> new CustomerNotFoundException(userId));

    var passwordHash = passwordEncoder.encode(newPassword);
    customerRepository.save(customer.changePassword(passwordHash));

    eventPublisher.publishEvent(new PasswordResetCompletedEvent(customer.getEmail()));
  }
}
