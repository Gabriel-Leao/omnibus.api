package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.usecase.ActivateStaffUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidActivationTokenException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.ActivationTokenGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.event.StaffRegisterEvent;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ativa contas de colaboradores criadas por um administrador usando o token de uso único enviado
 * por e-mail.
 *
 * <p>A ativação é o momento em que o colaborador define a própria senha. Como apenas o hash do
 * token é armazenado, o serviço localiza o token pelo hash e confirma que seu titular é um
 * colaborador ainda aguardando ativação antes de aplicar qualquer alteração. O token é revogado na
 * mesma transação, fazendo com que uma segunda tentativa com o mesmo link falhe.
 */
@Service
@RequiredArgsConstructor
public class ActivateStaffService implements ActivateStaffUseCase {

  private final ActivationTokenGeneratorPort tokenGenerator;
  private final UserTokenRepositoryPort tokenRepository;
  private final StaffRepositoryPort staffRepositoryPort;
  private final PasswordEncoderPort passwordEncoder;
  private final ApplicationEventPublisher eventPublisher;

  /**
   * Valida o token de ativação, define a senha do colaborador e ativa a conta.
   *
   * <p>O token é buscado pelo hash entre os tokens ativos do tipo {@code ACCOUNT_ACTIVATION}. Seu
   * titular deve existir como colaborador e ainda estar pendente de ativação. Em seguida, o token é
   * revogado, a conta é salva como ativa com a senha codificada e um {@link StaffRegisterEvent} é
   * publicado para envio do e-mail de boas-vindas após o commit.
   *
   * <p>Todas as falhas lançam a mesma exceção, impedindo que o chamador descubra se o token nunca
   * existiu, expirou, já foi usado ou pertence a outro tipo de conta. Tudo roda em uma única
   * transação: se qualquer etapa falhar, o token não é consumido.
   *
   * @param token       token de ativação em texto claro recebido por e-mail
   * @param rawPassword senha em texto claro escolhida pelo colaborador
   * @throws InvalidActivationTokenException quando o token é desconhecido, expirado, já usado ou
   *                                         não pertence a um colaborador aguardando ativação
   */
  @Override
  @Transactional
  public void execute(String token, String rawPassword) {
    UserToken userToken =
        tokenRepository
            .findActiveByTokenHash(tokenGenerator.hash(token), TokenType.ACCOUNT_ACTIVATION)
            .orElseThrow(InvalidActivationTokenException::new);

    Staff staff =
        staffRepositoryPort
            .findById(UUID.fromString(userToken.getUserId()))
            .orElseThrow(InvalidActivationTokenException::new);

    if (staff.getStatus() != UserStatus.PENDING_ACTIVATION) {
      throw new InvalidActivationTokenException();
    }

    tokenRepository.save(userToken.revoke());
    staffRepositoryPort.save(staff.activate(passwordEncoder.encode(rawPassword)));

    eventPublisher.publishEvent(new StaffRegisterEvent(staff.getEmail(), staff.getName()));
  }
}
