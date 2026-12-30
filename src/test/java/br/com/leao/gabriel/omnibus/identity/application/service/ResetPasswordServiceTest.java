package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.activeCustomer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.domain.exception.CustomerNotFoundException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import br.com.leao.gabriel.omnibus.identity.event.PasswordResetCompletedEvent;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class ResetPasswordServiceTest {

  private static final UUID CUSTOMER_UUID = UUID.fromString(CUSTOMER_ID);
  private static final String NEW_PASSWORD = "NewPassword@123";
  private static final String NEW_PASSWORD_HASH = "new-hashed-password";

  @Mock private CustomerRepositoryPort customerRepository;
  @Mock private PasswordEncoderPort passwordEncoder;
  @Mock private ApplicationEventPublisher eventPublisher;

  private ResetPasswordService service;

  @BeforeEach
  void setUp() {
    service = new ResetPasswordService(customerRepository, passwordEncoder, eventPublisher);
  }

  @Test
  @DisplayName("Should save the customer with the encoded new password, never the raw one")
  void shouldSaveCustomerWithEncodedPassword() {
    // given
    givenExistingCustomer();

    // when
    service.execute(CUSTOMER_UUID, NEW_PASSWORD);

    // then
    ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
    verify(customerRepository).save(saved.capture());
    assertThat(saved.getValue().getPasswordHash()).isEqualTo(NEW_PASSWORD_HASH);
    assertThat(saved.getValue().getPasswordHash()).isNotEqualTo(NEW_PASSWORD);
  }

  @Test
  @DisplayName("Should keep the customer identity and status when resetting the password")
  void shouldKeepCustomerIdentityAndStatus() {
    // given
    givenExistingCustomer();

    // when
    service.execute(CUSTOMER_UUID, NEW_PASSWORD);

    // then
    ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
    verify(customerRepository).save(saved.capture());
    assertThat(saved.getValue().getId()).isEqualTo(CUSTOMER_ID);
    assertThat(saved.getValue().getEmail()).isEqualTo(CUSTOMER_EMAIL);
    assertThat(saved.getValue().getStatus()).isEqualTo(UserStatus.ACTIVE);
  }

  @Test
  @DisplayName("Should warn the account holder only after the new password is saved")
  void shouldPublishEventAfterSaving() {
    // given
    givenExistingCustomer();

    // when
    service.execute(CUSTOMER_UUID, NEW_PASSWORD);

    // then
    InOrder order = inOrder(customerRepository, eventPublisher);
    order.verify(customerRepository).save(any(Customer.class));
    order.verify(eventPublisher).publishEvent(new PasswordResetCompletedEvent(CUSTOMER_EMAIL));
  }

  @Test
  @DisplayName("Should fail without side effects when the customer no longer exists")
  void shouldFailForUnknownCustomer() {
    // given
    when(customerRepository.findById(CUSTOMER_UUID)).thenReturn(Optional.empty());

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_UUID, NEW_PASSWORD))
        .isInstanceOf(CustomerNotFoundException.class)
        .hasMessageContaining(CUSTOMER_ID);
    verifyNoInteractions(passwordEncoder, eventPublisher);
  }

  private void givenExistingCustomer() {
    when(customerRepository.findById(CUSTOMER_UUID)).thenReturn(Optional.of(activeCustomer()));
    when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn(NEW_PASSWORD_HASH);
  }
}
