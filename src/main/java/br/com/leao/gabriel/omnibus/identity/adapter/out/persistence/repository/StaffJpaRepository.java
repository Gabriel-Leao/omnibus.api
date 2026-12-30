package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.repository;

import br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity.StaffJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositório Spring Data para persistência de colaboradores.
 */
public interface StaffJpaRepository extends JpaRepository<StaffJpaEntity, UUID> {

  /**
   * Busca uma entidade de colaborador pelo endereço de e-mail.
   */
  Optional<StaffJpaEntity> findByEmail(String email);

  /**
   * Verifica se existe uma entidade de colaborador com o e-mail informado.
   */
  boolean existsByEmail(String email);

  /**
   * Verifica se existe uma entidade de colaborador com o código de funcionário informado.
   */
  boolean existsByEmployeeCode(String employeeCode);
}
