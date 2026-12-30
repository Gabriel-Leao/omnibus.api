package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.PASSWORD_HASH;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.customer;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.staff;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.application.factory.AuthenticatedPrincipalFactory;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidCredentialsException;
import br.com.leao.gabriel.omnibus.identity.domain.model.AuthenticatedPrincipal;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.JwtTokenIssuerPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

  private static final String RAW_PASSWORD = "Password@123";
  private static final String WRONG_PASSWORD = "Wrong@123";
  private static final String ACCESS_TOKEN = "signed-access-token";
  private static final String GENERIC_MESSAGE = "Invalid email or password";

  @Mock private CustomerRepositoryPort customerRepository;
  @Mock private StaffRepositoryPort staffRepository;
  @Mock private PasswordEncoderPort passwordEncoder;
  @Mock private JwtTokenIssuerPort tokenIssuer;

  private AuthenticationService service;

  @BeforeEach
  void setUp() {
    service =
        new AuthenticationService(
            customerRepository,
            staffRepository,
            passwordEncoder,
            tokenIssuer,
            new AuthenticatedPrincipalFactory());
  }

  @Test
  @DisplayName("Should issue a customer access token when an active customer logs in")
  void shouldLogInActiveCustomer() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL))
        .thenReturn(Optional.of(customer(UserStatus.ACTIVE)));
    when(passwordEncoder.matches(RAW_PASSWORD, PASSWORD_HASH)).thenReturn(true);
    when(tokenIssuer.issueAccessToken(any(AuthenticatedPrincipal.class))).thenReturn(ACCESS_TOKEN);

    // when
    String token = service.execute(CUSTOMER_EMAIL, RAW_PASSWORD);

    // then
    assertThat(token).isEqualTo(ACCESS_TOKEN);
    verify(tokenIssuer)
        .issueAccessToken(
            new AuthenticatedPrincipal(CUSTOMER_ID, CUSTOMER_EMAIL, Set.of("ROLE_CUSTOMER")));
    verifyNoInteractions(staffRepository);
  }

  @ParameterizedTest(name = "role {0}")
  @DisplayName("Should issue a staff access token carrying the role of the staff member")
  @EnumSource(StaffRole.class)
  void shouldLogInActiveStaffWithTheirRole(StaffRole role) {
    // given
    when(customerRepository.findByEmail(STAFF_EMAIL)).thenReturn(Optional.empty());
    when(staffRepository.findByEmail(STAFF_EMAIL))
        .thenReturn(Optional.of(staff(UserStatus.ACTIVE, role)));
    when(passwordEncoder.matches(RAW_PASSWORD, PASSWORD_HASH)).thenReturn(true);
    when(tokenIssuer.issueAccessToken(any(AuthenticatedPrincipal.class))).thenReturn(ACCESS_TOKEN);

    // when
    String token = service.execute(STAFF_EMAIL, RAW_PASSWORD);

    // then
    assertThat(token).isEqualTo(ACCESS_TOKEN);
    verify(tokenIssuer)
        .issueAccessToken(
            new AuthenticatedPrincipal(STAFF_ID, STAFF_EMAIL, Set.of("ROLE_" + role.name())));
  }

  @Test
  @DisplayName("Should reject a customer that supplies the wrong password")
  void shouldRejectCustomerWithWrongPassword() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL))
        .thenReturn(Optional.of(customer(UserStatus.ACTIVE)));
    when(passwordEncoder.matches(WRONG_PASSWORD, PASSWORD_HASH)).thenReturn(false);

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_EMAIL, WRONG_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class)
        .hasMessage(GENERIC_MESSAGE);
    verifyNoInteractions(tokenIssuer);
  }

  @Test
  @DisplayName("Should reject a staff member that supplies the wrong password")
  void shouldRejectStaffWithWrongPassword() {
    // given
    when(customerRepository.findByEmail(STAFF_EMAIL)).thenReturn(Optional.empty());
    when(staffRepository.findByEmail(STAFF_EMAIL))
        .thenReturn(Optional.of(staff(UserStatus.ACTIVE, StaffRole.ADMIN)));
    when(passwordEncoder.matches(WRONG_PASSWORD, PASSWORD_HASH)).thenReturn(false);

    // when / then
    assertThatThrownBy(() -> service.execute(STAFF_EMAIL, WRONG_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class);
    verifyNoInteractions(tokenIssuer);
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should reject a customer that is not active even with the right password")
  @EnumSource(value = UserStatus.class, names = "ACTIVE", mode = EnumSource.Mode.EXCLUDE)
  void shouldRejectCustomerThatIsNotActive(UserStatus status) {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL)).thenReturn(Optional.of(customer(status)));
    when(passwordEncoder.matches(RAW_PASSWORD, PASSWORD_HASH)).thenReturn(true);

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_EMAIL, RAW_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class)
        .hasMessage(GENERIC_MESSAGE);
    verifyNoInteractions(tokenIssuer);
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should reject a staff member that is not active even with the right password")
  @EnumSource(
      value = UserStatus.class,
      names = {"ACTIVE", "PENDING_ACTIVATION"},
      mode = EnumSource.Mode.EXCLUDE)
  void shouldRejectStaffThatIsNotActive(UserStatus status) {
    // given
    when(customerRepository.findByEmail(STAFF_EMAIL)).thenReturn(Optional.empty());
    when(staffRepository.findByEmail(STAFF_EMAIL))
        .thenReturn(Optional.of(staff(status, StaffRole.EDITOR)));
    when(passwordEncoder.matches(RAW_PASSWORD, PASSWORD_HASH)).thenReturn(true);

    // when / then
    assertThatThrownBy(() -> service.execute(STAFF_EMAIL, RAW_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class);
    verifyNoInteractions(tokenIssuer);
  }

  @Test
  @DisplayName("Should not let a staff member log in before choosing a password")
  void shouldRejectStaffAwaitingActivation() {
    // given
    when(customerRepository.findByEmail(STAFF_EMAIL)).thenReturn(Optional.empty());
    when(staffRepository.findByEmail(STAFF_EMAIL))
        .thenReturn(Optional.of(staff(UserStatus.PENDING_ACTIVATION, StaffRole.ADMIN)));
    when(passwordEncoder.matches(RAW_PASSWORD, AuthenticationService.DUMMY_PASSWORD_HASH))
        .thenReturn(false);

    // when / then
    assertThatThrownBy(() -> service.execute(STAFF_EMAIL, RAW_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class);
    verify(passwordEncoder).matches(RAW_PASSWORD, AuthenticationService.DUMMY_PASSWORD_HASH);
    verifyNoInteractions(tokenIssuer);
  }

  @Test
  @DisplayName("Should answer exactly the same way for an unknown email as for a wrong password")
  void shouldNotRevealWhetherTheEmailExists() {
    // given
    when(customerRepository.findByEmail(any()))
        .thenAnswer(
            invocation ->
                CUSTOMER_EMAIL.equals(invocation.getArgument(0))
                    ? Optional.of(customer(UserStatus.ACTIVE))
                    : Optional.empty());
    when(staffRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());
    when(passwordEncoder.matches(WRONG_PASSWORD, PASSWORD_HASH)).thenReturn(false);
    when(passwordEncoder.matches(RAW_PASSWORD, AuthenticationService.DUMMY_PASSWORD_HASH))
        .thenReturn(false);

    // when
    Throwable unknownEmail =
        org.assertj.core.api.Assertions.catchThrowable(
            () -> service.execute("nobody@example.com", RAW_PASSWORD));
    Throwable wrongPassword =
        org.assertj.core.api.Assertions.catchThrowable(
            () -> service.execute(CUSTOMER_EMAIL, WRONG_PASSWORD));

    // then
    assertThat(unknownEmail).isInstanceOf(InvalidCredentialsException.class);
    assertThat(wrongPassword).isInstanceOf(InvalidCredentialsException.class);
    assertThat(unknownEmail.getMessage()).isEqualTo(wrongPassword.getMessage());
    verify(passwordEncoder).matches(RAW_PASSWORD, AuthenticationService.DUMMY_PASSWORD_HASH);
    verifyNoInteractions(tokenIssuer);
  }

  @Test
  @DisplayName("Should not fall back to a staff account when the customer password is wrong")
  void shouldNotTryStaffWhenCustomerIsFound() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL))
        .thenReturn(Optional.of(customer(UserStatus.ACTIVE)));
    when(passwordEncoder.matches(WRONG_PASSWORD, PASSWORD_HASH)).thenReturn(false);

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_EMAIL, WRONG_PASSWORD))
        .isInstanceOf(InvalidCredentialsException.class);
    verifyNoInteractions(staffRepository);
  }

  @Test
  @DisplayName("Should hand the submitted password and the stored hash to the encoder")
  void shouldCompareAgainstTheStoredHash() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL))
        .thenReturn(Optional.of(customer(UserStatus.ACTIVE)));
    when(passwordEncoder.matches(RAW_PASSWORD, PASSWORD_HASH)).thenReturn(true);
    when(tokenIssuer.issueAccessToken(any(AuthenticatedPrincipal.class))).thenReturn(ACCESS_TOKEN);

    // when
    service.execute(CUSTOMER_EMAIL, RAW_PASSWORD);

    // then
    ArgumentCaptor<String> raw = ArgumentCaptor.forClass(String.class);
    ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
    verify(passwordEncoder).matches(raw.capture(), hash.capture());
    assertThat(raw.getValue()).isEqualTo(RAW_PASSWORD);
    assertThat(hash.getValue()).isEqualTo(PASSWORD_HASH);
  }
}
