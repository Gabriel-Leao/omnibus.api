package br.com.leao.gabriel.omnibus.notification.application;

import br.com.leao.gabriel.omnibus.identity.event.CustomerRegisteredEvent;
import br.com.leao.gabriel.omnibus.identity.event.DuplicateRegistrationAttemptedEvent;
import br.com.leao.gabriel.omnibus.identity.event.OtpIssuedEvent;
import br.com.leao.gabriel.omnibus.identity.event.PasswordResetCompletedEvent;
import br.com.leao.gabriel.omnibus.identity.event.StaffRegisterEvent;
import br.com.leao.gabriel.omnibus.identity.event.StaffVerificationEmailEvent;
import br.com.leao.gabriel.omnibus.notification.adapter.out.EmailNotifier;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Listens to events published by the identity module and sends the corresponding notification.
 *
 * <p>This is the only class in the {@code notification} module that depends on the
 * {@code identity} module. Its dependency is limited to {@code identity.event}; it does not depend
 * on identity's domain model, application services, ports, or persistence.
 *
 * <p>Each identity event contains all information required to send its notification. The
 * notification module therefore never calls back into identity to retrieve additional data.
 *
 * <p>Notification-specific concerns, such as email subjects and templates, are owned by this
 * module. Identity only publishes what happened; notification decides how that event should be
 * communicated.
 */
@Component
@RequiredArgsConstructor
class IdentityNotificationListener {

  private final EmailNotifier emailNotifier;

  @Value("${app.frontend-url}")
  private String frontendUrl;

  /**
   * Sends a customer the one-time code that was issued for them.
   *
   * <p>The subject and tag come from the event, because identity decides which purpose the code
   * serves. The email is rendered from the {@code identity/otp} template.
   *
   * @param event the event describing the issued code
   */
  @ApplicationModuleListener
  void on(OtpIssuedEvent event) {
    Map<String, Object> variables = new HashMap<>();
    variables.put("subject", event.subject());
    variables.put("tag", event.tag());
    variables.put("name", event.name());
    variables.put("code", event.code());

    emailNotifier.send(event.email(), event.subject(), "identity/otp", variables);
  }

  /**
   * Sends a customer a welcome email once their account has been activated.
   *
   * <p>The email is rendered from the {@code identity/registration-confirmation} template, which
   * uses the customer layout.
   *
   * @param event the event describing the activated customer
   */
  @ApplicationModuleListener
  void on(CustomerRegisteredEvent event) {
    String subject = "Bem-vindo(a) à Omnibus!";

    Map<String, Object> variables = Map.of("subject", subject, "name", event.name());

    emailNotifier.send(event.email(), subject, "identity/registration-confirmation", variables);
  }

  /**
   * Warns the holder of an existing account that someone tried to register with their email
   * address.
   *
   * <p>The person who submitted the registration receives the same response as anyone else, so
   * this email is the only place where the duplicate is disclosed, and it goes to the legitimate
   * account holder.
   *
   * @param event the event carrying the email address that was already registered
   */
  @ApplicationModuleListener
  void on(DuplicateRegistrationAttemptedEvent event) {
    String subject = "Tentativa de cadastro na Omnibus";

    emailNotifier.send(
        event.email(), subject, "identity/duplicate-registration", Map.of("subject", subject));
  }

  /**
   * Confirms to a customer that their password has just been changed.
   *
   * <p>The message lets the account holder notice a reset they did not perform. It is rendered
   * from the {@code identity/password-reset} template.
   *
   * @param event the event carrying the email address of the customer
   */
  @ApplicationModuleListener
  void on(PasswordResetCompletedEvent event) {
    String subject = "Sua senha foi alterada com sucesso!";

    emailNotifier.send(
        event.email(), subject, "identity/password-reset", Map.of("subject", subject));
  }

  /**
   * Sends a staff member a welcome email once their account has been activated.
   *
   * <p>The email is rendered from the {@code identity/staff-registration-confirmation} template,
   * which uses the staff layout so that it cannot be mistaken for a customer email.
   *
   * @param event the event describing the activated staff member
   */
  @ApplicationModuleListener
  void on(StaffRegisterEvent event) {
    String subject = "Bem-vindo(a) à equipe Omnibus!";
    Map<String, Object> variables = Map.of("subject", subject, "name", event.name());

    emailNotifier.send(
        event.email(), subject, "identity/staff-registration-confirmation", variables);
  }

  /**
   * Sends a new staff member the link they must follow to confirm their account.
   *
   * <p>The link is built here, not in identity: the configured front-end URL, followed by the
   * {@code /admin/staff/activate} route, with the token as a query parameter. The front end reads
   * the token and submits it to the API together with the chosen password.
   *
   * <p>The email is rendered from the {@code identity/staff-verification} template, which shows
   * the link as a button and, as a fallback, as plain text.
   *
   * @param event the event carrying the activation token and recipient
   */
  @ApplicationModuleListener
  void on(StaffVerificationEmailEvent event) {
    Map<String, Object> variables = new HashMap<>();
    variables.put("subject", event.subject());
    variables.put("tag", event.tag());
    variables.put("name", event.name());
    variables.put("url", buildActivationUrl(event.token()));

    emailNotifier.send(event.email(), event.subject(), "identity/staff-verification", variables);
  }

  private String buildActivationUrl(String token) {
    return UriComponentsBuilder.fromUriString(frontendUrl)
        .path("/admin/staff/activate")
        .queryParam("token", token)
        .build()
        .toUriString();
  }
}
