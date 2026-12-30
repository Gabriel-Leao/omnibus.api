package br.com.leao.gabriel.omnibus.identity.application.usecase;

import java.time.LocalDate;

/**
 * Caso de uso para cadastro de uma nova conta de cliente.
 *
 * <p>Deliberadamente não retorna resultado: independentemente de o e-mail já estar cadastrado, o
 * chamador não recebe uma resposta diferenciável, evitando enumeração de usuários pelo endpoint de
 * cadastro.
 */
public interface RegisterCustomerUseCase {

  /**
   * Cadastra uma nova conta de cliente.
   *
   * @param name        nome do cliente
   * @param email       endereço de e-mail do cliente
   * @param rawPassword senha em texto claro do cliente
   * @param birthDate   data de nascimento do cliente
   * @param photoUrl    URL opcional da foto de perfil do cliente
   */
  void execute(String name, String email, String rawPassword, LocalDate birthDate, String photoUrl);
}
