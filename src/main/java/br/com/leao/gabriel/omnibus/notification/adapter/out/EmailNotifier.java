package br.com.leao.gabriel.omnibus.notification.adapter.out;

import jakarta.mail.internet.MimeMessage;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Envia e-mails usando SMTP via {@link JavaMailSender}.
 *
 * <p>Substitui o antigo par {@code EmailSenderPort}/{@code SmtpEmailSenderAdapter}. Aquele port
 * vivia em {@code identity} e seus métodos recebiam {@code Customer}/{@code TokenType}, obrigando
 * esta classe a importar o modelo de domínio de {@code identity} apenas para implementá-lo —
 * exatamente o acoplamento que um módulo {@code notification} separado existe para evitar. Não há
 * mais port aqui porque nada fora deste módulo chama esta classe diretamente: {@code identity}
 * apenas publica eventos, e {@code IdentityNotificationListener} — o único chamador — vive neste
 * mesmo módulo. Um port existe para inverter uma dependência entre fronteiras de módulo; dentro de
 * um único módulo, uma classe simples basta.
 *
 * <p>Anotado com {@link Async @Async} porque o listener que o invoca executa após a transação do
 * módulo publicador já ter sido confirmada e a resposta HTTP ter sido retornada — o envio de e-mail
 * nunca deve bloquear esse fluxo. Falhas de envio são apenas registradas em log, mantendo o
 * comportamento de melhor esforço.
 */
@Component
@RequiredArgsConstructor
public class EmailNotifier {

  private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);

  private final JavaMailSender mailSender;
  private final EmailTemplateRenderer templateRenderer;

  @Value("${spring.mail.from}")
  private String senderAddress;

  /**
   * Renderiza o template indicado com as variáveis fornecidas e envia o resultado como e-mail HTML.
   *
   * @param to           o endereço de e-mail do destinatário
   * @param subject      o assunto do e-mail
   * @param templateName o nome do template, relativo a {@code email/} — ex.:
   *                     {@code "identity/otp"}
   * @param variables    as variáveis disponibilizadas para o template
   */
  @Async
  public void send(String to, String subject, String templateName, Map<String, Object> variables) {
    try {
      String bodyHtml = templateRenderer.render(templateName, variables);
      MimeMessage mimeMessage = mailSender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "UTF-8");
      helper.setFrom(senderAddress);
      helper.setTo(to);
      helper.setSubject(subject);
      helper.setText(bodyHtml, true);
      mailSender.send(mimeMessage);
    } catch (Exception e) {
      log.error("Failed to send email (subject='{}') to {}", subject, to, e);
    }
  }
}
