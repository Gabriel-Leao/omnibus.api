package br.com.leao.gabriel.omnibus.identity;

import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffDepartment;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Builds real domain objects in a known state, so that tests exercise the actual business rules
 * instead of mocked entities.
 *
 * <p>Every object is created through {@code reconstruct(...)}, which is how the persistence layer
 * rebuilds them, so they already carry an identifier and audit timestamps.
 */
public final class IdentityFixtures {

  public static final String CUSTOMER_ID = "11111111-1111-4111-8111-111111111111";
  public static final String STAFF_ID = "22222222-2222-4222-8222-222222222222";
  public static final String CUSTOMER_NAME = "Gabriel Leão";
  public static final String CUSTOMER_EMAIL = "gabriel@example.com";
  public static final String STAFF_NAME = "João Silva";
  public static final String STAFF_EMAIL = "joao.silva@omnibus.com";
  public static final String EMPLOYEE_CODE = "EMP-001";
  public static final String PASSWORD_HASH = "hashed-password";
  public static final String PHOTO_URL = "https://example.com/photo.jpg";
  public static final LocalDate BIRTH_DATE = LocalDate.of(1990, 5, 20);
  public static final LocalDate HIRED_AT = LocalDate.of(2024, 3, 1);

  private static final Duration CREATED_AGO = Duration.ofDays(30);
  private static final Duration UPDATED_AGO = Duration.ofDays(1);

  private IdentityFixtures() {}

  public static Customer customer(UserStatus status) {
    Instant now = Instant.now();
    Instant deletedAt = status == UserStatus.PENDING_DELETION ? now.minus(UPDATED_AGO) : null;
    return Customer.reconstruct(
        CUSTOMER_ID,
        CUSTOMER_NAME,
        CUSTOMER_EMAIL,
        PASSWORD_HASH,
        status,
        now.minus(CREATED_AGO),
        now.minus(UPDATED_AGO),
        deletedAt,
        BIRTH_DATE,
        PHOTO_URL);
  }

  public static Customer pendingCustomer() {
    return customer(UserStatus.PENDING_ACTIVATION);
  }

  public static Customer activeCustomer() {
    return customer(UserStatus.ACTIVE);
  }

  public static Staff staff(UserStatus status, StaffRole role) {
    Instant now = Instant.now();
    Instant deletedAt = status == UserStatus.PENDING_DELETION ? now.minus(UPDATED_AGO) : null;
    String passwordHash = status == UserStatus.PENDING_ACTIVATION ? null : PASSWORD_HASH;
    return Staff.reconstruct(
        STAFF_ID,
        STAFF_NAME,
        STAFF_EMAIL,
        passwordHash,
        status,
        now.minus(CREATED_AGO),
        now.minus(UPDATED_AGO),
        deletedAt,
        role,
        EMPLOYEE_CODE,
        StaffDepartment.IT,
        HIRED_AT);
  }

  public static Staff pendingStaff() {
    return staff(UserStatus.PENDING_ACTIVATION, StaffRole.VIEWER);
  }

  public static Staff activeStaff(StaffRole role) {
    return staff(UserStatus.ACTIVE, role);
  }

  /**
   * Builds a persisted token in an arbitrary state.
   *
   * @param expiresIn how long from now the token expires; negative when it has already expired
   * @param createdAgo how long ago the token was issued
   */
  public static UserToken token(
      String userId,
      String codeHash,
      TokenType type,
      TokenStatus status,
      int attempts,
      Duration expiresIn,
      Duration createdAgo) {
    Instant now = Instant.now();
    Instant usedAt = status == TokenStatus.USED ? now.minus(Duration.ofSeconds(30)) : null;
    Instant revokedAt = status == TokenStatus.REVOKED ? now.minus(Duration.ofSeconds(30)) : null;
    return UserToken.reconstruct(
        1L,
        userId,
        codeHash,
        type,
        null,
        attempts,
        status,
        now.plus(expiresIn),
        now.minus(createdAgo),
        usedAt,
        revokedAt);
  }

  /** A token that is active, valid for 15 more minutes and was issued long enough ago to resend. */
  public static UserToken activeToken(String userId, String codeHash, TokenType type) {
    return token(
        userId,
        codeHash,
        type,
        TokenStatus.ACTIVE,
        0,
        Duration.ofMinutes(15),
        Duration.ofMinutes(5));
  }
}
