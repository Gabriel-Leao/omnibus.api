package br.com.leao.gabriel.omnibus.kernel.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configura a especificação OpenAPI exposta pela aplicação.
 */
@Configuration
public class OpenApiConfig {

  /**
   * Declara os metadados da API e o esquema Bearer JWT usado pelos endpoints protegidos.
   *
   * @return a definição OpenAPI da aplicação
   */
  @Bean
  public OpenAPI omnibusOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Omnibus API")
                .description("API for managing the Omnibus platform.")
                .version("v1"))
        .components(
            new Components()
                .addSecuritySchemes(
                    "bearerAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
  }
}
