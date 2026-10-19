package br.com.leao.gabriel.omnibus.notification.application;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import br.com.leao.gabriel.omnibus.identity.event.CustomerRegisteredEvent;
import br.com.leao.gabriel.omnibus.identity.event.DuplicateRegistrationAttemptedEvent;
import br.com.leao.gabriel.omnibus.identity.event.OtpIssuedEvent;
import br.com.leao.gabriel.omnibus.identity.event.PasswordResetCompletedEvent;
import br.com.leao.gabriel.omnibus.identity.event.StaffRegisterEvent;
import br.com.leao.gabriel.omnibus.identity.event.StaffVerificationEmailEvent;
import br.com.leao.gabriel.omnibus.notification.adapter.out.EmailNotifier;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class IdentityNotificationListenerTest {

  private static final String EMAIL = "gabriel@example.com";
  private static final String NAME = "Gabriel Leão";
  private static final String FRONTEND_URL = "https://omnibus.example.com";

  @Mock private EmailNotifier emailNotifier;

  private IdentityNotificationListener listener;

  @BeforeEach
  void setUp() {
    listener = new IdentityNotificationListener(emailNotifier);
    ReflectionTestUtils.setField(listener, "frontendUrl", FRONTEND_URL);
  }

  @Test
  @DisplayName("Should email the one-time code using the subject and tag chosen by identity")
  void shouldSendOtpEmail() {
    // given
    var event = new OtpIssuedEvent(EMAIL, NAME, "482913", "Ative sua conta", "Ative sua conta");

    // when
    listener.on(event);

    // then
    verify(emailNotifier)
        .send(
            eq(EMAIL),
            eq("Ative sua conta"),
            eq("identity/otp"),
            eq(
                Map.of(
                    "subject", "Ative sua conta",
                    "tag", "Ative sua conta",
                    "name", NAME,
                    "code", "482913")));
  }

  @Test
  @DisplayName("Should welcome a customer once the account is activated")
  void shouldWelcomeCustomer() {
    // when
    listener.on(new CustomerRegisteredEvent(EMAIL, NAME));

    // then
    verify(emailNotifier)
        .send(
            eq(EMAIL),
            eq("Bem-vindo(a) à Omnibus!"),
            eq("identity/registration-confirmation"),
            eq(Map.of("subject", "Bem-vindo(a) à Omnibus!", "name", NAME)));
  }

  @Test
  @DisplayName("Should warn the holder of an existing account about a duplicate signup")
  void shouldWarnAboutDuplicateRegistration() {
    // when
    listener.on(new DuplicateRegistrationAttemptedEvent(EMAIL));

    // then
    verify(emailNotifier)
        .send(
            eq(EMAIL),
            eq("Tentativa de cadastro na Omnibus"),
            eq("identity/duplicate-registration"),
            eq(Map.of("subject", "Tentativa de cadastro na Omnibus")));
  }

  @Test
  @DisplayName("Should confirm a password change so the holder can spot a reset they did not do")
  void shouldConfirmPasswordReset() {
    // when
    listener.on(new PasswordResetCompletedEvent(EMAIL));

    // then
    verify(emailNotifier)
        .send(
            eq(EMAIL),
            eq("Sua senha foi alterada com sucesso!"),
            eq("identity/password-reset"),
            eq(Map.of("subject", "Sua senha foi alterada com sucesso!")));
  }

  @Test
  @DisplayName("Should welcome a staff member with the staff template")
  void shouldWelcomeStaff() {
    // when
    listener.on(new StaffRegisterEvent(EMAIL, NAME));

    // then
    verify(emailNotifier)
        .send(
            eq(EMAIL),
            eq("Bem-vindo(a) à equipe Omnibus!"),
            eq("identity/staff-registration-confirmation"),
            eq(Map.of("subject", "Bem-vindo(a) à equipe Omnibus!", "name", NAME)));
  }

  @Test
  @DisplayName("Should build the activation link from the frontend URL and the plain token")
  void shouldBuildStaffActivationLink() {
    // given
    var event =
        new StaffVerificationEmailEvent(
            EMAIL, NAME, "plain-token", "Ative sua conta", "Ative sua conta");

    // when
    listener.on(event);

    // then
    verify(emailNotifier)
        .send(
            eq(EMAIL),
            eq("Ative sua conta"),
            eq("identity/staff-verification"),
            eq(
                Map.of(
                    "subject",
                    "Ative sua conta",
                    "tag",
                    "Ative sua conta",
                    "name",
                    NAME,
                    "url",
                    FRONTEND_URL + "/admin/staff/activate?token=plain-token")));
  }
}
