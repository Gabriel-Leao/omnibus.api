package br.com.leao.gabriel.omnibus.notification.adapter.out;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.spring6.dialect.SpringStandardDialect;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Configura um {@link TemplateEngine} Thymeleaf dedicado à renderização de corpos de e-mail.
 *
 * <p>Um engine dedicado, em vez do engine autoconfigurado para views web, mantém a renderização de
 * e-mails independente de qualquer comportamento de resolução de views do Spring MVC, já que esses
 * templates nunca são servidos como páginas web.
 *
 * <p>O dialeto padrão do engine é substituído explicitamente por {@link SpringStandardDialect} para
 * que expressões (ex.: {@code ${name}}) sejam avaliadas com SpringEL em vez de OGNL. O {@code
 * StandardDialect} comum usado por padrão exige a biblioteca {@code ognl}, que não está no
 * classpath; o {@code SpringStandardDialect} usa SpringEL, que já vem no {@code spring-core}.
 */
@Configuration
class ThymeleafEmailConfig {

  /**
   * Constrói o {@link TemplateEngine} usado para renderizar os templates em
   * {@code src/main/resources/notification/templates/email/}.
   *
   * <p>Templates específicos de um módulo ficam em sua própria subpasta — ex.:
   * {@code email/identity/otp.html} — para que, quando outros módulos passarem a enviar e-mails,
   * seus templates não colidam com os de {@code identity}. O arquivo {@code email/layout.html}
   * permanece na raiz compartilhada por ser estrutura genérica, sem dono único.
   *
   * @return o template engine configurado
   */
  @Bean
  TemplateEngine emailTemplateEngine() {
    ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
    resolver.setPrefix("notification/templates/");
    resolver.setSuffix(".html");
    resolver.setTemplateMode(TemplateMode.HTML);
    resolver.setCharacterEncoding("UTF-8");
    resolver.setCacheable(true);

    TemplateEngine templateEngine = new TemplateEngine();
    templateEngine.setTemplateResolver(resolver);
    templateEngine.setDialect(new SpringStandardDialect());
    return templateEngine;
  }
}
