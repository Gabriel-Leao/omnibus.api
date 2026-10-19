package br.com.leao.gabriel.omnibus.identity.domain.model;

import java.time.Instant;
import java.util.Objects;
import lombok.Getter;

/**
 * Base domain model for user accounts.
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
   * Initialises the state shared by every kind of account.
   *
   * <p>The name, email address, status and account type are mandatory. The deletion timestamp must
   * be present if, and only if, the status is {@link UserStatus#PENDING_DELETION}.
   *
   * @param id           the account identifier, or {@code null} before the account is persisted
   * @param name         the account holder's name
   * @param email        the account's email address
   * @param passwordHash the encoded password, or {@code null} while none has been set
   * @param status       the lifecycle status of the account
   * @param accountType  the kind of account
   * @param createdAt    when the account was created, or {@code null} before it is persisted
   * @param updatedAt    when the account was last updated, or {@code null} before it is persisted
   * @param deletedAt    when deletion was requested, or {@code null} if it was not
   * @throws NullPointerException if the name, email, status or account type is {@code null}
   * @throws IllegalStateException if the deletion timestamp is inconsistent with the status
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
