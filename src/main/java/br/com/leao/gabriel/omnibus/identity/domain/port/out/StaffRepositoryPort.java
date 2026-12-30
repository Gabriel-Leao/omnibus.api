package br.com.leao.gabriel.omnibus.identity.domain.port.out;

import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de saída para operações de persistência de colaboradores.
 */
public interface StaffRepositoryPort {

  /**
   * Salva um colaborador.
   */
  Staff save(Staff staff);

  /**
   * Busca um colaborador pelo identificador.
   */
  Optional<Staff> findById(UUID id);

  /**
   * Busca um colaborador pelo endereço de e-mail.
   */
  Optional<Staff> findByEmail(String email);

  /**
   * Verifica se existe um colaborador com o e-mail informado.
   */
  boolean existsByEmail(String email);

  /**
   * Verifica se existe um colaborador com o código de funcionário informado.
   */
  boolean existsByEmployeeCode(String employeeCode);
}
