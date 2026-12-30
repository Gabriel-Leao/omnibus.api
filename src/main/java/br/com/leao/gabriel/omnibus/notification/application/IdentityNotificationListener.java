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
 * Escuta os eventos publicados pelo módulo {@code identity} e envia a notificação correspondente.
 *
 * <p>Esta é a única classe do módulo {@code notification} que depende do módulo {@code identity}.
 * Sua dependência é limitada a {@code identity.event}; ela não depende do modelo de domínio,
 * serviços de aplicação, ports ou persistência de {@code identity}.
 *
 * <p>Cada evento de {@code identity} carrega todas as informações necessárias para enviar sua
 * notificação. Por isso, o módulo de notificações nunca consulta {@code identity} para buscar dados
 * adicionais.
 *
 * <p>Preocupações específicas de notificação, como assuntos e templates de e-mail, pertencem a este
 * módulo. {@code identity} apenas publica o que aconteceu; {@code notification} decide como esse
 * evento será comunicado.
 */
@Component
@RequiredArgsConstructor
class IdentityNotificationListener {

  private final EmailNotifier emailNotifier;

  @Value("${app.frontend-url}")
  private String frontendUrl;

  /**
   * Envia ao cliente o código de uso único emitido para ele.
   *
   * <p>O assunto e a tag vêm do evento, pois {@code identity} decide a finalidade do código. O
   * e-mail é renderizado a partir do template {@code identity/otp}.
   *
   * @param event o evento que descreve o código emitido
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
   * Envia ao cliente um e-mail de boas-vindas após a ativação da sua conta.
   *
   * <p>O e-mail é renderizado a partir do template {@code identity/registration-confirmation}, que
   * utiliza o layout de clientes.
   *
   * @param event o evento que descreve o cliente ativado
   */
  @ApplicationModuleListener
  void on(CustomerRegisteredEvent event) {
    String subject = "Bem-vindo(a) à Omnibus!";

    Map<String, Object> variables = Map.of("subject", subject, "name", event.name());

    emailNotifier.send(event.email(), subject, "identity/registration-confirmation", variables);
  }

  /**
   * Alerta o titular de uma conta existente de que alguém tentou se cadastrar com o seu e-mail.
   *
   * <p>Quem submeteu o cadastro recebe a mesma resposta que qualquer outra pessoa, portanto este
   * e-mail é o único lugar onde a duplicidade é informada, e é enviado ao titular legítimo da
   * conta.
   *
   * @param event o evento que carrega o e-mail já cadastrado
   */
  @ApplicationModuleListener
  void on(DuplicateRegistrationAttemptedEvent event) {
    String subject = "Tentativa de cadastro na Omnibus";

    emailNotifier.send(
        event.email(), subject, "identity/duplicate-registration", Map.of("subject", subject));
  }

  /**
   * Confirma ao cliente que sua senha acabou de ser alterada.
   *
   * <p>A mensagem permite que o titular perceba uma redefinição que não foi feita por ele. É
   * renderizada a partir do template {@code identity/password-reset}.
   *
   * @param event o evento que carrega o e-mail do cliente
   */
  @ApplicationModuleListener
  void on(PasswordResetCompletedEvent event) {
    String subject = "Sua senha foi alterada com sucesso!";

    emailNotifier.send(
        event.email(), subject, "identity/password-reset", Map.of("subject", subject));
  }

  /**
   * Envia ao colaborador um e-mail de boas-vindas após a ativação da sua conta.
   *
   * <p>O e-mail é renderizado a partir do template {@code
   * identity/staff-registration-confirmation}, que utiliza o layout de colaboradores para não ser
   * confundido com um e-mail de cliente.
   *
   * @param event o evento que descreve o colaborador ativado
   */
  @ApplicationModuleListener
  void on(StaffRegisterEvent event) {
    String subject = "Bem-vindo(a) à equipe Omnibus!";
    Map<String, Object> variables = Map.of("subject", subject, "name", event.name());

    emailNotifier.send(
        event.email(), subject, "identity/staff-registration-confirmation", variables);
  }

  /**
   * Envia ao novo colaborador o link que ele deve acessar para confirmar sua conta.
   *
   * <p>O link é montado aqui, e não em {@code identity}: a URL configurada do front-end seguida da
   * rota {@code /admin/staff/activate}, com o token como parâmetro de query. O front-end lê o token
   * e o envia à API junto com a senha escolhida.
   *
   * <p>O e-mail é renderizado a partir do template {@code identity/staff-verification}, que exibe o
   * link como botão e, como alternativa, em texto simples.
   *
   * @param event o evento que carrega o token de ativação e o destinatário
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
