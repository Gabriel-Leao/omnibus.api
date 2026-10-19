package br.com.leao.gabriel.omnibus.notification.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EmailNotifierTest {

  private static final String SENDER = "no-reply@omnibus.com";
  private static final String RECIPIENT = "gabriel@example.com";
  private static final String SUBJECT = "Ative sua conta";
  private static final Map<String, Object> VARIABLES = Map.of("code", "482913");

  @Mock private JavaMailSender mailSender;
  @Mock private EmailTemplateRenderer templateRenderer;

  private EmailNotifier notifier;

  @BeforeEach
  void setUp() {
    notifier = new EmailNotifier(mailSender, templateRenderer);
    ReflectionTestUtils.setField(notifier, "senderAddress", SENDER);
  }

  @Test
  @DisplayName("Should send an HTML email from the configured sender to the recipient")
  void shouldSendRenderedHtmlEmail() throws Exception {
    // given
    MimeMessage message = new MimeMessage((Session) null);
    when(templateRenderer.render("identity/otp", VARIABLES)).thenReturn("<p>482913</p>");
    when(mailSender.createMimeMessage()).thenReturn(message);

    // when
    notifier.send(RECIPIENT, SUBJECT, "identity/otp", VARIABLES);

    // then
    verify(mailSender).send(message);
    assertThat(message.getSubject()).isEqualTo(SUBJECT);
    assertThat(message.getFrom()[0].toString()).isEqualTo(SENDER);
    assertThat(message.getAllRecipients()[0].toString()).isEqualTo(RECIPIENT);
    assertThat(message.getContent().toString()).contains("<p>482913</p>");
    assertThat(message.getDataHandler().getContentType()).contains("text/html");
  }

  @Test
  @DisplayName("Should not break the caller, nor send anything, when the template fails to render")
  void shouldSwallowRenderFailure() {
    // given
    when(templateRenderer.render("identity/otp", VARIABLES))
        .thenThrow(new IllegalStateException("template missing"));

    // when
    notifier.send(RECIPIENT, SUBJECT, "identity/otp", VARIABLES);

    // then
    verify(mailSender, never()).send(any(MimeMessage.class));
  }

  @Test
  @DisplayName("Should not break the caller when the mail server is unavailable")
  void shouldSwallowDeliveryFailure() {
    // given
    MimeMessage message = new MimeMessage((Session) null);
    when(templateRenderer.render("identity/otp", VARIABLES)).thenReturn("<p>482913</p>");
    when(mailSender.createMimeMessage()).thenReturn(message);
    org.mockito.Mockito.doThrow(new MailSendException("smtp down")).when(mailSender).send(message);

    // when
    notifier.send(RECIPIENT, SUBJECT, "identity/otp", VARIABLES);

    // then
    verify(mailSender).send(message);
  }

  @Test
  @DisplayName("Should send asynchronously so that delivery never blocks the HTTP response")
  void shouldBeAsynchronous() throws NoSuchMethodException {
    // when
    var method =
        EmailNotifier.class.getMethod("send", String.class, String.class, String.class, Map.class);

    // then
    assertThat(method.isAnnotationPresent(Async.class)).isTrue();
  }
}
