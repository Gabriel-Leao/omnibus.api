package br.com.leao.gabriel.omnibus.identity.domain.model;

import java.time.Instant;
import java.util.Objects;
import lombok.Getter;

/**
 * Modelo de domínio base para contas de usuário.
 */
@Getter
public abstract class UserAccount {

  private final String id;
  private final String name;
  private final String email;
  private final String passwordHash;
  private final UserStatus status;
  private final AccountType accountType;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant deletedAt;

  /**
   * Inicializa o estado compartilhado por todos os tipos de conta.
   *
   * <p>Nome, e-mail, status e tipo de conta são obrigatórios. O timestamp de exclusão deve estar
   * presente se, e somente se, o status for {@link UserStatus#PENDING_DELETION}.
   *
   * @param id           identificador da conta, ou {@code null} antes da persistência
   * @param name         nome do titular da conta
   * @param email        endereço de e-mail da conta
   * @param passwordHash senha codificada, ou {@code null} enquanto nenhuma foi definida
   * @param status       status do ciclo de vida da conta
   * @param accountType  tipo da conta
   * @param createdAt    data de criação, ou {@code null} antes da persistência
   * @param updatedAt    data da última atualização, ou {@code null} antes da persistência
   * @param deletedAt    data da solicitação de exclusão, ou {@code null} se não houve
   * @throws NullPointerException se nome, e-mail, status ou tipo de conta for {@code null}
   * @throws IllegalStateException se o timestamp de exclusão for inconsistente com o status
   */
  protected UserAccount(
      String id,
      String name,
      String email,
      String passwordHash,
      UserStatus status,
      AccountType accountType,
      Instant createdAt,
      Instant updatedAt,
      Instant deletedAt) {
    this.id = id;
    this.name = Objects.requireNonNull(name, "Name must not be null");
    this.email = Objects.requireNonNull(email, "Email must not be null");
    this.passwordHash = passwordHash;
    this.status = Objects.requireNonNull(status, "Status must not be null");
    this.accountType = Objects.requireNonNull(accountType, "Account type must not be null");
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.deletedAt = validateDeletedAtConsistency(status, deletedAt);
  }

  private static Instant validateDeletedAtConsistency(UserStatus status, Instant deletedAt) {
    boolean isPendingDeletion = status == UserStatus.PENDING_DELETION;
    if (isPendingDeletion == (deletedAt == null)) {
      throw new IllegalStateException(
          "deletedAt must be set if and only if status is PENDING_DELETION");
    }
    return deletedAt;
  }
}
