package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_NAME;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.pendingCustomer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.application.factory.AuthenticatedPrincipalFactory;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.VerificationAttemptsExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.AuthenticatedPrincipal;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.JwtTokenIssuerPort;
import br.com.leao.gabriel.omnibus.identity.event.CustomerRegisteredEvent;
import java.util.Set;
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
class ActivateAccountServiceTest {

  private static final String CODE = "482913";
  private static final String ACCESS_TOKEN = "signed-access-token";

  @Mock private OtpVerifier otpVerifier;
  @Mock private CustomerRepositoryPort customerRepository;
  @Mock private JwtTokenIssuerPort tokenIssuer;
  @Mock private ApplicationEventPublisher eventPublisher;

  private ActivateAccountService service;

  @BeforeEach
  void setUp() {
    service =
        new ActivateAccountService(
            otpVerifier,
            customerRepository,
            tokenIssuer,
            new AuthenticatedPrincipalFactory(),
            eventPublisher);
  }

  @Test
  @DisplayName("Should verify the code against the activation purpose")
  void shouldVerifyCodeForActivation() {
    // given
    givenVerifiedPendingCustomer();

    // when
    service.execute(CUSTOMER_EMAIL, CODE);

    // then
    verify(otpVerifier).verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION);
  }

  @Test
  @DisplayName("Should save the customer as active and return an access token")
  void shouldActivateCustomerAndReturnAccessToken() {
    // given
    givenVerifiedPendingCustomer();

    // when
    String accessToken = service.execute(CUSTOMER_EMAIL, CODE);

    // then
    ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
    verify(customerRepository).save(saved.capture());
    assertThat(saved.getValue().getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(saved.getValue().getId()).isEqualTo(CUSTOMER_ID);
    assertThat(accessToken).isEqualTo(ACCESS_TOKEN);
  }

  @Test
  @DisplayName("Should issue the access token with the customer role only")
  void shouldIssueTokenForCustomerPrincipal() {
    // given
    givenVerifiedPendingCustomer();

    // when
    service.execute(CUSTOMER_EMAIL, CODE);

    // then
    verify(tokenIssuer)
        .issueAccessToken(
            new AuthenticatedPrincipal(CUSTOMER_ID, CUSTOMER_EMAIL, Set.of("ROLE_CUSTOMER")));
  }

  @Test
  @DisplayName("Should publish the welcome event for the activated customer")
  void shouldPublishWelcomeEvent() {
    // given
    givenVerifiedPendingCustomer();

    // when
    service.execute(CUSTOMER_EMAIL, CODE);

    // then
    verify(eventPublisher).publishEvent(new CustomerRegisteredEvent(CUSTOMER_EMAIL, CUSTOMER_NAME));
  }

  @Test
  @DisplayName("Should not activate nor issue a token when the code is invalid")
  void shouldNotActivateWhenCodeIsInvalid() {
    // given
    when(otpVerifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION))
        .thenThrow(new InvalidVerificationCodeException());

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_EMAIL, CODE))
        .isInstanceOf(InvalidVerificationCodeException.class);
    verifyNoInteractions(customerRepository, tokenIssuer, eventPublisher);
  }

  @Test
  @DisplayName("Should not activate nor issue a token when attempts are exhausted")
  void shouldNotActivateWhenAttemptsAreExhausted() {
    // given
    when(otpVerifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION))
        .thenThrow(new VerificationAttemptsExceededException());

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_EMAIL, CODE))
        .isInstanceOf(VerificationAttemptsExceededException.class);
    verifyNoInteractions(customerRepository, tokenIssuer, eventPublisher);
  }

  @Test
  @DisplayName("Should keep the failed attempt counted even though the request is rejected")
  void shouldNotRollBackFailedAttempts() throws NoSuchMethodException {
    // when
    Transactional transactional =
        ActivateAccountService.class
            .getMethod("execute", String.class, String.class)
            .getAnnotation(Transactional.class);

    // then
    assertThat(transactional.noRollbackFor())
        .contains(
            InvalidVerificationCodeException.class, VerificationAttemptsExceededException.class);
  }

  private void givenVerifiedPendingCustomer() {
    when(otpVerifier.verify(CUSTOMER_EMAIL, CODE, TokenType.ACCOUNT_ACTIVATION))
        .thenReturn(pendingCustomer());
    when(customerRepository.save(any(Customer.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(tokenIssuer.issueAccessToken(any(AuthenticatedPrincipal.class))).thenReturn(ACCESS_TOKEN);
  }
}
