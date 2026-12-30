package br.com.leao.gabriel.omnibus.identity.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import lombok.Getter;

/**
 * Modelo de domínio que representa uma conta de cliente.
 */
@Getter
public class Customer extends UserAccount {

  private final LocalDate birthDate;
  private final String photoUrl;

  private Customer(
      String id,
      String name,
      String email,
      String passwordHash,
      UserStatus status,
      Instant createdAt,
      Instant updatedAt,
      Instant deletedAt,
      LocalDate birthDate,
      String photoUrl) {
    super(
        id,
        name,
        email,
        passwordHash,
        status,
        AccountType.CUSTOMER,
        createdAt,
        updatedAt,
        deletedAt);
    this.birthDate = validateBirthDate(birthDate);
    this.photoUrl = photoUrl;
  }

  /**
   * Cria um novo cliente no estado de ativação pendente.
   */
  public static Customer register(
      String name, String email, String passwordHash, LocalDate birthDate, String photoUrl) {
    return new Customer(
        null,
        name,
        email,
        passwordHash,
        UserStatus.PENDING_ACTIVATION,
        null,
        null,
        null,
        birthDate,
        photoUrl);
  }

  /**
   * Reconstrói um cliente a partir dos dados persistidos.
   */
  public static Customer reconstruct(
      String id,
      String name,
      String email,
      String passwordHash,
      UserStatus status,
      Instant createdAt,
      Instant updatedAt,
      Instant deletedAt,
      LocalDate birthDate,
      String photoUrl) {
    Objects.requireNonNull(id, "Id must not be null when reconstructing a persisted customer");
    Objects.requireNonNull(createdAt, "CreatedAt must not be null when reconstructing");
    Objects.requireNonNull(updatedAt, "UpdatedAt must not be null when reconstructing");
    return new Customer(
        id,
        name,
        email,
        passwordHash,
        status,
        createdAt,
        updatedAt,
        deletedAt,
        birthDate,
        photoUrl);
  }

  private static LocalDate validateBirthDate(LocalDate birthDate) {
    Objects.requireNonNull(birthDate, "Birth date must not be null");
    if (birthDate.isAfter(LocalDate.now())) {
      throw new IllegalArgumentException("Birth date cannot be in the future");
    }
    return birthDate;
  }

  /**
   * Verifica se este cliente pode utilizar um OTP do tipo informado.
   *
   * @param tokenType finalidade do OTP a ser verificada
   * @return {@code true} quando o cliente estiver elegível para usar o OTP
   */
  public boolean canUseOtp(TokenType tokenType) {
    return switch (tokenType) {
      case ACCOUNT_ACTIVATION -> getStatus() == UserStatus.PENDING_ACTIVATION;
      case PASSWORD_RESET, EMAIL_CHANGE -> isActivated();
    };
  }

  /**
   * Retorna uma cópia deste cliente com um novo hash de senha.
   *
   * @param passwordHash o novo hash de senha
   * @return o cliente com a senha atualizada
   */
  public Customer changePassword(String passwordHash) {
    Objects.requireNonNull(passwordHash, "Password hash must not be null");

    return new Customer(
        getId(),
        getName(),
        getEmail(),
        passwordHash,
        getStatus(),
        getCreatedAt(),
        getUpdatedAt(),
        getDeletedAt(),
        birthDate,
        photoUrl);
  }

  /**
   * Retorna uma cópia deste cliente com transição para {@link UserStatus#ACTIVE}.
   */
  public Customer activate() {
    if (getStatus() != UserStatus.PENDING_ACTIVATION) {
      throw new IllegalStateException("Only pending customer accounts can be activated");
    }
    return new Customer(
        getId(),
        getName(),
        getEmail(),
        getPasswordHash(),
        UserStatus.ACTIVE,
        getCreatedAt(),
        Instant.now(),
        null,
        birthDate,
        photoUrl);
  }

  /**
   * Cria uma instância de cliente marcada como pendente de exclusão.
   */
  public Customer requestDeletion() {
    return new Customer(
        getId(),
        getName(),
        getEmail(),
        getPasswordHash(),
        UserStatus.PENDING_DELETION,
        getCreatedAt(),
        Instant.now(),
        Instant.now(),
        birthDate,
        photoUrl);
  }

  /**
   * Retorna se esta conta de cliente está ativa.
   *
   * @return {@code true} quando a conta estiver ativa
   */
  public boolean isActivated() {
    return UserStatus.ACTIVE.equals(getStatus());
  }
}
