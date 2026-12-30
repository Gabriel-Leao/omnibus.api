package br.com.leao.gabriel.omnibus.notification.adapter.out;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

/**
 * Renderiza corpos de e-mail a partir dos templates Thymeleaf armazenados em {@code
 * notification/templates/}.
 *
 * <p>É um helper de infraestrutura local a {@link EmailNotifier}: não conhece o domínio de nenhum
 * módulo e existe apenas para manter a marcação HTML fora daquela classe.
 */
@Component
@RequiredArgsConstructor
class EmailTemplateRenderer {

  private final TemplateEngine emailTemplateEngine;

  /**
   * Renderiza o template de e-mail indicado com as variáveis fornecidas.
   *
   * @param templateName o nome do template, relativo a {@code email/} e sem o sufixo {@code .html}
   *                     — ex.: {@code "identity/otp"}
   * @param variables    as variáveis disponibilizadas para o template; valores podem ser
   *                     {@code null}
   * @return o documento HTML renderizado
   */
  String render(String templateName, Map<String, Object> variables) {
    Context context = new Context();
    context.setVariables(variables);
    return emailTemplateEngine.process("email/" + templateName, context);
  }
}
