package br.com.leao.gabriel.omnibus.identity.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import lombok.Getter;

/**
 * Domain model representing a staff account.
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
   * Creates a staff member on behalf of an administrator, in the pending activation state and
   * without a password.
   *
   * <p>The staff member chooses a password later, when activating the account through
   * {@link #activate(String)}.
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
   * Reconstructs a staff member from persisted data.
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
   * Returns a copy of this staff member with the given password hash, transitioned to {@link
   * UserStatus#ACTIVE}.
   *
   * <p>Only an account in the pending activation state can be activated. The identifier, creation
   * timestamp and profile data are preserved, and the update timestamp is refreshed.
   *
   * @param passwordHash the encoded password chosen by the staff member
   * @return the activated staff member
   * @throws NullPointerException if {@code passwordHash} is {@code null}
   * @throws IllegalStateException if the account is not pending activation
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
