package br.com.leao.gabriel.omnibus.identity.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import lombok.Getter;

/**
 * Modelo de domínio que representa uma conta de colaborador.
 */
@Getter
public class Staff extends UserAccount {

  private final StaffRole role;
  private final String employeeCode;
  private final StaffDepartment department;
  private final LocalDate hiredAt;

  private Staff(
      String id,
      String name,
      String email,
      String passwordHash,
      UserStatus status,
      Instant createdAt,
      Instant updatedAt,
      Instant deletedAt,
      StaffRole role,
      String employeeCode,
      StaffDepartment department,
      LocalDate hiredAt) {
    super(
        id, name, email, passwordHash, status, AccountType.STAFF, createdAt, updatedAt, deletedAt);
    this.role = Objects.requireNonNull(role, "Role must not be null");
    this.employeeCode = Objects.requireNonNull(employeeCode, "Employee code must not be null");
    this.department = department;
    this.hiredAt = Objects.requireNonNull(hiredAt, "Hired at must not be null");
  }

  /**
   * Cria um colaborador em nome de um administrador, no estado de ativação pendente e sem senha.
   *
   * <p>O colaborador escolhe uma senha posteriormente, ao ativar a conta por meio de {@link
   * #activate(String)}.
   */
  public static Staff createByAdmin(
      String name,
      String email,
      StaffRole role,
      String employeeCode,
      StaffDepartment department,
      LocalDate hiredAt) {
    return new Staff(
        null,
        name,
        email,
        null,
        UserStatus.PENDING_ACTIVATION,
        null,
        null,
        null,
        role,
        employeeCode,
        department,
        hiredAt);
  }

  /**
   * Reconstrói um colaborador a partir dos dados persistidos.
   */
  public static Staff reconstruct(
      String id,
      String name,
      String email,
      String passwordHash,
      UserStatus status,
      Instant createdAt,
      Instant updatedAt,
      Instant deletedAt,
      StaffRole role,
      String employeeCode,
      StaffDepartment department,
      LocalDate hiredAt) {
    Objects.requireNonNull(id, "Id must not be null when reconstructing a persisted staff");
    Objects.requireNonNull(createdAt, "CreatedAt must not be null when reconstructing");
    Objects.requireNonNull(updatedAt, "UpdatedAt must not be null when reconstructing");
    return new Staff(
        id,
        name,
        email,
        passwordHash,
        status,
        createdAt,
        updatedAt,
        deletedAt,
        role,
        employeeCode,
        department,
        hiredAt);
  }

  /**
   * Retorna uma cópia deste colaborador com o hash de senha fornecido e transição para {@link
   * UserStatus#ACTIVE}.
   *
   * <p>Apenas uma conta em ativação pendente pode ser ativada. Identificador, timestamp de criação
   * e dados de perfil são preservados, e o timestamp de atualização é renovado.
   *
   * @param passwordHash senha codificada escolhida pelo colaborador
   * @return o colaborador ativado
   * @throws NullPointerException se {@code passwordHash} for {@code null}
   * @throws IllegalStateException se a conta não estiver pendente de ativação
   */
  public Staff activate(String passwordHash) {
    Objects.requireNonNull(passwordHash, "Password hash must not be null");
    if (getStatus() != UserStatus.PENDING_ACTIVATION) {
      throw new IllegalStateException("Only pending staff accounts can be activated");
    }
    return reconstruct(
        getId(),
        getName(),
        getEmail(),
        passwordHash,
        UserStatus.ACTIVE,
        getCreatedAt(),
        Instant.now(),
        getDeletedAt(),
        role,
        employeeCode,
        department,
        hiredAt);
  }
}
