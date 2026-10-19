package br.com.leao.gabriel.omnibus.identity.domain.model;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.BIRTH_DATE;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_NAME;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.PASSWORD_HASH;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.PHOTO_URL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.customer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CustomerTest {

  private static final String NEW_PASSWORD_HASH = "new-hashed-password";

  @Test
  @DisplayName("Should register a customer as pending activation, without id or audit dates")
  void shouldRegisterCustomerAsPendingActivation() {
    // when
    Customer customer =
        Customer.register(CUSTOMER_NAME, CUSTOMER_EMAIL, PASSWORD_HASH, BIRTH_DATE, PHOTO_URL);

    // then
    assertThat(customer.getId()).isNull();
    assertThat(customer.getCreatedAt()).isNull();
    assertThat(customer.getUpdatedAt()).isNull();
    assertThat(customer.getDeletedAt()).isNull();
    assertThat(customer.getStatus()).isEqualTo(UserStatus.PENDING_ACTIVATION);
    assertThat(customer.getAccountType()).isEqualTo(AccountType.CUSTOMER);
    assertThat(customer.getName()).isEqualTo(CUSTOMER_NAME);
    assertThat(customer.getEmail()).isEqualTo(CUSTOMER_EMAIL);
    assertThat(customer.getPasswordHash()).isEqualTo(PASSWORD_HASH);
    assertThat(customer.getBirthDate()).isEqualTo(BIRTH_DATE);
    assertThat(customer.getPhotoUrl()).isEqualTo(PHOTO_URL);
  }

  @Test
  @DisplayName("Should register a customer without a photo")
  void shouldRegisterCustomerWithoutPhoto() {
    // when
    Customer customer =
        Customer.register(CUSTOMER_NAME, CUSTOMER_EMAIL, PASSWORD_HASH, BIRTH_DATE, null);

    // then
    assertThat(customer.getPhotoUrl()).isNull();
  }

  @Test
  @DisplayName("Should accept a customer born today")
  void shouldAcceptBirthDateOfToday() {
    // when
    Customer customer =
        Customer.register(CUSTOMER_NAME, CUSTOMER_EMAIL, PASSWORD_HASH, LocalDate.now(), null);

    // then
    assertThat(customer.getBirthDate()).isEqualTo(LocalDate.now());
  }

  @Test
  @DisplayName("Should reject a birth date in the future")
  void shouldRejectFutureBirthDate() {
    // given
    LocalDate tomorrow = LocalDate.now().plusDays(1);

    // when / then
    assertThatThrownBy(
            () -> Customer.register(CUSTOMER_NAME, CUSTOMER_EMAIL, PASSWORD_HASH, tomorrow, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Birth date cannot be in the future");
  }

  @Test
  @DisplayName("Should reject a customer without birth date")
  void shouldRejectMissingBirthDate() {
    // when / then
    assertThatThrownBy(
            () -> Customer.register(CUSTOMER_NAME, CUSTOMER_EMAIL, PASSWORD_HASH, null, null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("Birth date must not be null");
  }

  @Test
  @DisplayName("Should reject a customer without name")
  void shouldRejectMissingName() {
    // when / then
    assertThatThrownBy(
            () -> Customer.register(null, CUSTOMER_EMAIL, PASSWORD_HASH, BIRTH_DATE, null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("Name must not be null");
  }

  @Test
  @DisplayName("Should reject a customer without email")
  void shouldRejectMissingEmail() {
    // when / then
    assertThatThrownBy(
            () -> Customer.register(CUSTOMER_NAME, null, PASSWORD_HASH, BIRTH_DATE, null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("Email must not be null");
  }

  @Test
  @DisplayName("Should require an id when reconstructing a persisted customer")
  void shouldRequireIdWhenReconstructing() {
    // given
    Instant now = Instant.now();

    // when / then
    assertThatThrownBy(
            () ->
                Customer.reconstruct(
                    null,
                    CUSTOMER_NAME,
                    CUSTOMER_EMAIL,
                    PASSWORD_HASH,
                    UserStatus.ACTIVE,
                    now,
                    now,
                    null,
                    BIRTH_DATE,
                    null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should require audit dates when reconstructing a persisted customer")
  void shouldRequireAuditDatesWhenReconstructing() {
    // given
    Instant now = Instant.now();

    // when / then
    assertThatThrownBy(
            () ->
                Customer.reconstruct(
                    CUSTOMER_ID,
                    CUSTOMER_NAME,
                    CUSTOMER_EMAIL,
                    PASSWORD_HASH,
                    UserStatus.ACTIVE,
                    null,
                    now,
                    null,
                    BIRTH_DATE,
                    null))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(
            () ->
                Customer.reconstruct(
                    CUSTOMER_ID,
                    CUSTOMER_NAME,
                    CUSTOMER_EMAIL,
                    PASSWORD_HASH,
                    UserStatus.ACTIVE,
                    now,
                    null,
                    null,
                    BIRTH_DATE,
                    null))
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  @DisplayName("Should not accept a deletion date on an account that is not pending deletion")
  void shouldRejectDeletionDateOutsidePendingDeletion() {
    // given
    Instant now = Instant.now();

    // when / then
    assertThatThrownBy(
            () ->
                Customer.reconstruct(
                    CUSTOMER_ID,
                    CUSTOMER_NAME,
                    CUSTOMER_EMAIL,
                    PASSWORD_HASH,
                    UserStatus.ACTIVE,
                    now,
                    now,
                    now,
                    BIRTH_DATE,
                    null))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  @DisplayName("Should require a deletion date when the account is pending deletion")
  void shouldRequireDeletionDateWhenPendingDeletion() {
    // given
    Instant now = Instant.now();

    // when / then
    assertThatThrownBy(
            () ->
                Customer.reconstruct(
                    CUSTOMER_ID,
                    CUSTOMER_NAME,
                    CUSTOMER_EMAIL,
                    PASSWORD_HASH,
                    UserStatus.PENDING_DELETION,
                    now,
                    now,
                    null,
                    BIRTH_DATE,
                    null))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  @DisplayName("Should activate a pending customer keeping identity and profile data")
  void shouldActivatePendingCustomer() {
    // given
    Customer pending = IdentityFixtures.pendingCustomer();

    // when
    Customer activated = pending.activate();

    // then
    assertThat(activated.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(activated.isActivated()).isTrue();
    assertThat(activated.getId()).isEqualTo(pending.getId());
    assertThat(activated.getName()).isEqualTo(pending.getName());
    assertThat(activated.getEmail()).isEqualTo(pending.getEmail());
    assertThat(activated.getPasswordHash()).isEqualTo(pending.getPasswordHash());
    assertThat(activated.getBirthDate()).isEqualTo(pending.getBirthDate());
    assertThat(activated.getPhotoUrl()).isEqualTo(pending.getPhotoUrl());
    assertThat(activated.getCreatedAt()).isEqualTo(pending.getCreatedAt());
    assertThat(activated.getUpdatedAt()).isAfter(pending.getUpdatedAt());
    assertThat(activated.getDeletedAt()).isNull();
  }

  @Test
  @DisplayName("Should leave the original customer untouched when activating")
  void shouldNotMutateOriginalCustomerOnActivation() {
    // given
    Customer pending = IdentityFixtures.pendingCustomer();

    // when
    pending.activate();

    // then
    assertThat(pending.getStatus()).isEqualTo(UserStatus.PENDING_ACTIVATION);
    assertThat(pending.isActivated()).isFalse();
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should only activate customers that are pending activation")
  @EnumSource(
      value = UserStatus.class,
      names = "PENDING_ACTIVATION",
      mode = EnumSource.Mode.EXCLUDE)
  void shouldNotActivateCustomerThatIsNotPending(UserStatus status) {
    // given
    Customer customer = customer(status);

    // when / then
    assertThatThrownBy(customer::activate).isInstanceOf(IllegalStateException.class);
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should allow an activation code only while the account is pending activation")
  @EnumSource(UserStatus.class)
  void shouldAllowActivationOtpOnlyWhilePendingActivation(UserStatus status) {
    // given
    Customer customer = customer(status);

    // when
    boolean allowed = customer.canUseOtp(TokenType.ACCOUNT_ACTIVATION);

    // then
    assertThat(allowed).isEqualTo(status == UserStatus.PENDING_ACTIVATION);
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should allow a password reset code only for active accounts")
  @EnumSource(UserStatus.class)
  void shouldAllowPasswordResetOtpOnlyForActiveAccounts(UserStatus status) {
    // given
    Customer customer = customer(status);

    // when
    boolean allowed = customer.canUseOtp(TokenType.PASSWORD_RESET);

    // then
    assertThat(allowed).isEqualTo(status == UserStatus.ACTIVE);
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should allow an email change code only for active accounts")
  @EnumSource(UserStatus.class)
  void shouldAllowEmailChangeOtpOnlyForActiveAccounts(UserStatus status) {
    // given
    Customer customer = customer(status);

    // when
    boolean allowed = customer.canUseOtp(TokenType.EMAIL_CHANGE);

    // then
    assertThat(allowed).isEqualTo(status == UserStatus.ACTIVE);
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should report a customer as activated only when its status is ACTIVE")
  @EnumSource(UserStatus.class)
  void shouldReportActivatedOnlyWhenActive(UserStatus status) {
    // when
    boolean activated = customer(status).isActivated();

    // then
    assertThat(activated).isEqualTo(status == UserStatus.ACTIVE);
  }

  @Test
  @DisplayName("Should change the password hash keeping everything else")
  void shouldChangePassword() {
    // given
    Customer customer = IdentityFixtures.activeCustomer();

    // when
    Customer changed = customer.changePassword(NEW_PASSWORD_HASH);

    // then
    assertThat(changed.getPasswordHash()).isEqualTo(NEW_PASSWORD_HASH);
    assertThat(customer.getPasswordHash()).isEqualTo(PASSWORD_HASH);
    assertThat(changed.getId()).isEqualTo(customer.getId());
    assertThat(changed.getEmail()).isEqualTo(customer.getEmail());
    assertThat(changed.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(changed.getBirthDate()).isEqualTo(customer.getBirthDate());
    assertThat(changed.getCreatedAt()).isEqualTo(customer.getCreatedAt());
  }

  @Test
  @DisplayName("Should reject a null password hash when changing the password")
  void shouldRejectNullPasswordHash() {
    // given
    Customer customer = IdentityFixtures.activeCustomer();

    // when / then
    assertThatThrownBy(() -> customer.changePassword(null))
        .isInstanceOf(NullPointerException.class)
        .hasMessage("Password hash must not be null");
  }

  @Test
  @DisplayName("Should mark the customer as pending deletion and record when it was requested")
  void shouldRequestDeletion() {
    // given
    Customer customer = IdentityFixtures.activeCustomer();
    Instant before = Instant.now();

    // when
    Customer pendingDeletion = customer.requestDeletion();

    // then
    assertThat(pendingDeletion.getStatus()).isEqualTo(UserStatus.PENDING_DELETION);
    assertThat(pendingDeletion.getDeletedAt()).isBetween(before, Instant.now());
    assertThat(pendingDeletion.getId()).isEqualTo(customer.getId());
    assertThat(pendingDeletion.getUpdatedAt()).isAfter(customer.getUpdatedAt());
    assertThat(customer.getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(customer.getDeletedAt()).isNull();
  }
}
