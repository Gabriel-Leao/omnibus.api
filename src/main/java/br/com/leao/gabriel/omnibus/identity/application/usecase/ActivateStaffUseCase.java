package br.com.leao.gabriel.omnibus.identity.application.usecase;

import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidActivationTokenException;

/**
 * Caso de uso para ativação de uma conta de colaborador criada por um administrador.
 */
public interface ActivateStaffUseCase {

  /**
   * Ativa a conta de colaborador associada ao token informado e define sua senha.
   *
   * <p>Em caso de sucesso, o token é revogado para impedir reutilização e o colaborador é
   * notificado de que o cadastro foi concluído.
   *
   * @param token       token de ativação em texto claro recebido por e-mail
   * @param rawPassword senha em texto claro escolhida pelo colaborador
   * @throws InvalidActivationTokenException quando o token é desconhecido, expirado, já usado ou
   *                                         não pertence a um colaborador aguardando ativação
   */
  void execute(String token, String rawPassword);
}
