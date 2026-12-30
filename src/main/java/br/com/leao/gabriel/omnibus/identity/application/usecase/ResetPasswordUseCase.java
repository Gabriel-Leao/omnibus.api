package br.com.leao.gabriel.omnibus.identity.application.usecase;

import java.util.UUID;

/**
 * Caso de uso para redefinição da senha de um cliente.
 */
public interface ResetPasswordUseCase {

  /**
   * Redefine a senha do cliente especificado.
   *
   * @param userId      identificador do cliente
   * @param newPassword nova senha em texto claro
   */
  void execute(UUID userId, String newPassword);
}
