package br.com.leao.gabriel.omnibus.notification.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Renders the real templates, so a broken placeholder or layout is caught before an email goes out. */
class EmailTemplateRendererTest {

  private final EmailTemplateRenderer renderer =
      new EmailTemplateRenderer(new ThymeleafEmailConfig().emailTemplateEngine());

  @Test
  @DisplayName("Should show the one-time code, the tag and the subject in the code email")
  void shouldRenderOtpEmail() {
    // when
    String html =
        renderer.render(
            "identity/otp",
            Map.of("subject", "Ative sua conta", "tag", "Ative sua conta", "code", "482913"));

    // then
    assertThat(html).contains("482913").contains("Ative sua conta").contains("15 minutos");
  }

  @Test
  @DisplayName("Should put the activation link in the button and as plain text in the staff email")
  void shouldRenderStaffVerificationEmail() {
    // given
    String url = "https://omnibus.example.com/admin/staff/activate?token=abc";

    // when
    String html =
        renderer.render(
            "identity/staff-verification",
            Map.of("subject", "Ative", "tag", "Ative", "name", "João", "url", url));

    // then
    assertThat(html).contains("href=\"" + url + "\"").contains("João");
    assertThat(html.split(java.util.regex.Pattern.quote(url), -1).length).isGreaterThan(2);
  }

  @Test
  @DisplayName("Should escape markup in user supplied names instead of injecting it in the email")
  void shouldEscapeHtmlInNames() {
    // when
    String html =
        renderer.render(
            "identity/staff-verification",
            Map.of(
                "subject", "Ative",
                "tag", "Ative",
                "name", "<script>alert(1)</script>",
                "url", "https://omnibus.example.com"));

    // then
    assertThat(html).doesNotContain("<script>alert(1)</script>").contains("&lt;script&gt;");
  }

  @ParameterizedTest(name = "{0}")
  @DisplayName("Should render every email template without leaving a placeholder unresolved")
  @MethodSource("templates")
  void shouldRenderEveryTemplate(String template, Map<String, Object> variables) {
    // when
    String html = renderer.render(template, variables);

    // then
    assertThat(html)
        .isNotBlank()
        .doesNotContain("${")
        .doesNotContain("th:text")
        .doesNotContain("th:href")
        .doesNotContain("th:replace")
        .doesNotContain("th:insert")
        .doesNotContain("th:fragment");
  }

  static Stream<Arguments> templates() {
    Map<String, Object> full =
        Map.of(
            "subject", "Assunto",
            "tag", "Etiqueta",
            "name", "Gabriel",
            "code", "482913",
            "url", "https://omnibus.example.com");
    return Stream.of(
        Arguments.of("identity/otp", full),
        Arguments.of("identity/registration-confirmation", full),
        Arguments.of("identity/duplicate-registration", full),
        Arguments.of("identity/password-reset", full),
        Arguments.of("identity/staff-registration-confirmation", full),
        Arguments.of("identity/staff-verification", full));
  }
}
