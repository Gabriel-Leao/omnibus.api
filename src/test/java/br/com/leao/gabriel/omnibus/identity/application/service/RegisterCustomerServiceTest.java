package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.BIRTH_DATE;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_NAME;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.PASSWORD_HASH;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.PHOTO_URL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import br.com.leao.gabriel.omnibus.identity.event.DuplicateRegistrationAttemptedEvent;
import br.com.leao.gabriel.omnibus.identity.event.OtpIssuedEvent;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
class RegisterCustomerServiceTest {

  private static final String RAW_PASSWORD = "Password@123";
  private static final String ACTIVATION_CODE = "482913";

  @Mock private CustomerRepositoryPort customerRepository;
  @Mock private PasswordEncoderPort passwordEncoder;
  @Mock private ApplicationEventPublisher eventPublisher;
  @Mock private VerificationTokenIssuer verificationTokenIssuer;

  private RegisterCustomerService service;

  @BeforeEach
  void setUp() {
    service =
        new RegisterCustomerService(
            customerRepository, passwordEncoder, eventPublisher, verificationTokenIssuer);
  }

  @Test
  @DisplayName("Should save a new customer pending activation with the encoded password")
  void shouldSaveNewCustomerPendingActivation() {
    // given
    givenNewEmail();

    // when
    service.execute(CUSTOMER_NAME, CUSTOMER_EMAIL, RAW_PASSWORD, BIRTH_DATE, PHOTO_URL);

    // then
    ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
    verify(customerRepository).save(saved.capture());
    Customer customer = saved.getValue();
    assertThat(customer.getStatus()).isEqualTo(UserStatus.PENDING_ACTIVATION);
    assertThat(customer.getName()).isEqualTo(CUSTOMER_NAME);
    assertThat(customer.getEmail()).isEqualTo(CUSTOMER_EMAIL);
    assertThat(customer.getBirthDate()).isEqualTo(BIRTH_DATE);
    assertThat(customer.getPhotoUrl()).isEqualTo(PHOTO_URL);
    assertThat(customer.getPasswordHash()).isEqualTo(PASSWORD_HASH);
    assertThat(customer.getPasswordHash()).isNotEqualTo(RAW_PASSWORD);
  }

  @Test
  @DisplayName("Should issue an activation code for the saved customer and publish it by event")
  void shouldIssueActivationCodeAndPublishOtpEvent() {
    // given
    givenNewEmail();

    // when
    service.execute(CUSTOMER_NAME, CUSTOMER_EMAIL, RAW_PASSWORD, BIRTH_DATE, PHOTO_URL);

    // then
    verify(verificationTokenIssuer).issue(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION);
    verify(eventPublisher)
        .publishEvent(
            new OtpIssuedEvent(
                CUSTOMER_EMAIL,
                CUSTOMER_NAME,
                ACTIVATION_CODE,
                TokenType.ACCOUNT_ACTIVATION.getEmailSubject(),
                TokenType.ACCOUNT_ACTIVATION.getEmailTag()));
  }

  @Test
  @DisplayName("Should only notify the account holder when the email is already registered")
  void shouldNotifyHolderWhenEmailIsAlreadyRegistered() {
    // given
    when(customerRepository.existsByEmail(CUSTOMER_EMAIL)).thenReturn(true);

    // when
    service.execute(CUSTOMER_NAME, CUSTOMER_EMAIL, RAW_PASSWORD, BIRTH_DATE, PHOTO_URL);

    // then
    verify(eventPublisher).publishEvent(new DuplicateRegistrationAttemptedEvent(CUSTOMER_EMAIL));
    verify(customerRepository, never()).save(any());
    verifyNoInteractions(passwordEncoder, verificationTokenIssuer);
  }

  @Test
  @DisplayName("Should not persist nor notify when the customer data is invalid")
  void shouldNotPersistCustomerWithFutureBirthDate() {
    // given
    LocalDate tomorrow = LocalDate.now().plusDays(1);
    when(customerRepository.existsByEmail(CUSTOMER_EMAIL)).thenReturn(false);
    when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(PASSWORD_HASH);

    // when / then
    assertThatThrownBy(
            () -> service.execute(CUSTOMER_NAME, CUSTOMER_EMAIL, RAW_PASSWORD, tomorrow, null))
        .isInstanceOf(IllegalArgumentException.class);
    verify(customerRepository, never()).save(any());
    verifyNoInteractions(verificationTokenIssuer, eventPublisher);
  }

  @Test
  @DisplayName(
      "Should run in a single transaction so that no email is sent for a rolled back signup")
  void shouldRunInATransaction() throws NoSuchMethodException {
    // when
    var method =
        RegisterCustomerService.class.getMethod(
            "execute", String.class, String.class, String.class, LocalDate.class, String.class);

    // then
    assertThat(method.getAnnotation(Transactional.class)).isNotNull();
  }

  private void givenNewEmail() {
    when(customerRepository.existsByEmail(CUSTOMER_EMAIL)).thenReturn(false);
    when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(PASSWORD_HASH);
    when(customerRepository.save(any(Customer.class)))
        .thenAnswer(invocation -> persisted(invocation.getArgument(0)));
    when(verificationTokenIssuer.issue(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION))
        .thenReturn(ACTIVATION_CODE);
  }

  private static Customer persisted(Customer customer) {
    Instant now = Instant.now();
    return Customer.reconstruct(
        CUSTOMER_ID,
        customer.getName(),
        customer.getEmail(),
        customer.getPasswordHash(),
        customer.getStatus(),
        now,
        now,
        null,
        customer.getBirthDate(),
        customer.getPhotoUrl());
  }
}
