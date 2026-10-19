package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_NAME;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.customer;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.token;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.domain.exception.DailyTokenLimitExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.ResendCooldownActiveException;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.event.OtpIssuedEvent;
import java.time.Duration;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class SendOtpServiceTest {

  private static final String OTP = "482913";

  @Mock private CustomerRepositoryPort customerRepository;
  @Mock private VerificationTokenIssuer verificationTokenIssuer;
  @Mock private ApplicationEventPublisher eventPublisher;
  @Mock private UserTokenRepositoryPort userTokenRepository;

  private SendOtpService service;

  @BeforeEach
  void setUp() {
    service =
        new SendOtpService(
            customerRepository, verificationTokenIssuer, eventPublisher, userTokenRepository);
  }

  @ParameterizedTest(name = "{1} code for a customer with status {0}")
  @DisplayName("Should send a code only to customers that are allowed to use it")
  @MethodSource("statusAndPurposeMatrix")
  void shouldSendCodeOnlyToEligibleCustomers(UserStatus status, TokenType type, boolean eligible) {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL)).thenReturn(Optional.of(customer(status)));
    if (eligible) {
      when(userTokenRepository.findLatestByUserIdAndType(CUSTOMER_ID, type))
          .thenReturn(Optional.empty());
      when(verificationTokenIssuer.issue(CUSTOMER_ID, type)).thenReturn(OTP);
    }

    // when
    service.execute(CUSTOMER_EMAIL, type);

    // then
    if (eligible) {
      verify(verificationTokenIssuer).issue(CUSTOMER_ID, type);
      verify(eventPublisher)
          .publishEvent(
              new OtpIssuedEvent(
                  CUSTOMER_EMAIL, CUSTOMER_NAME, OTP, type.getEmailSubject(), type.getEmailTag()));
    } else {
      verifyNoInteractions(verificationTokenIssuer, eventPublisher, userTokenRepository);
    }
  }

  @Test
  @DisplayName("Should complete silently when the email is not registered")
  void shouldCompleteSilentlyForUnknownEmail() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL)).thenReturn(Optional.empty());

    // when
    service.execute(CUSTOMER_EMAIL, TokenType.PASSWORD_RESET);

    // then
    verifyNoInteractions(verificationTokenIssuer, eventPublisher, userTokenRepository);
  }

  @Test
  @DisplayName("Should refuse to resend a code while the cooldown is still running")
  void shouldRefuseResendDuringCooldown() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL))
        .thenReturn(Optional.of(customer(UserStatus.PENDING_ACTIVATION)));
    when(userTokenRepository.findLatestByUserIdAndType(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION))
        .thenReturn(Optional.of(tokenIssuedSecondsAgo(10)));

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_EMAIL, TokenType.ACCOUNT_ACTIVATION))
        .isInstanceOf(ResendCooldownActiveException.class);
    verifyNoInteractions(verificationTokenIssuer, eventPublisher);
  }

  @Test
  @DisplayName("Should resend a code once the cooldown has elapsed")
  void shouldResendAfterCooldown() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL))
        .thenReturn(Optional.of(customer(UserStatus.PENDING_ACTIVATION)));
    when(userTokenRepository.findLatestByUserIdAndType(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION))
        .thenReturn(Optional.of(tokenIssuedSecondsAgo(UserToken.RESEND_COOLDOWN_SECONDS + 5)));
    when(verificationTokenIssuer.issue(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION)).thenReturn(OTP);

    // when
    service.execute(CUSTOMER_EMAIL, TokenType.ACCOUNT_ACTIVATION);

    // then
    verify(verificationTokenIssuer).issue(CUSTOMER_ID, TokenType.ACCOUNT_ACTIVATION);
    verify(eventPublisher).publishEvent(any(OtpIssuedEvent.class));
  }

  @Test
  @DisplayName("Should not publish the code when the daily limit has been reached")
  void shouldNotPublishWhenDailyLimitIsReached() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL))
        .thenReturn(Optional.of(customer(UserStatus.ACTIVE)));
    when(userTokenRepository.findLatestByUserIdAndType(CUSTOMER_ID, TokenType.PASSWORD_RESET))
        .thenReturn(Optional.empty());
    when(verificationTokenIssuer.issue(CUSTOMER_ID, TokenType.PASSWORD_RESET))
        .thenThrow(new DailyTokenLimitExceededException());

    // when / then
    assertThatThrownBy(() -> service.execute(CUSTOMER_EMAIL, TokenType.PASSWORD_RESET))
        .isInstanceOf(DailyTokenLimitExceededException.class);
    verifyNoInteractions(eventPublisher);
  }

  static Stream<Arguments> statusAndPurposeMatrix() {
    Stream.Builder<Arguments> matrix = Stream.builder();
    for (UserStatus status : UserStatus.values()) {
      for (TokenType type : TokenType.values()) {
        boolean eligible =
            type == TokenType.ACCOUNT_ACTIVATION
                ? status == UserStatus.PENDING_ACTIVATION
                : status == UserStatus.ACTIVE;
        matrix.add(Arguments.of(status, type, eligible));
      }
    }
    return matrix.build();
  }

  private static UserToken tokenIssuedSecondsAgo(long seconds) {
    return token(
        CUSTOMER_ID,
        "hash",
        TokenType.ACCOUNT_ACTIVATION,
        TokenStatus.ACTIVE,
        0,
        Duration.ofMinutes(15),
        Duration.ofSeconds(seconds));
  }
}
