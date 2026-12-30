package br.com.leao.gabriel.omnibus.kernel.config;

import br.com.leao.gabriel.omnibus.kernel.adapter.in.web.security.JwtAuthenticationFilter;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Configuração central do Spring Security: cadeia de filtros, hierarquia de papéis e beans de
 * infraestrutura.
 */
@Configuration
@EnableMethodSecurity // enables @PreAuthorize on service/controller methods
public class SecurityConfig {

  @Value("${app.frontend-url}")
  private String frontendUrl;

  /**
   * Declara a hierarquia de papéis de staff: um ADMIN possui implicitamente todas as authorities de
   * MANAGER, que possui as de EDITOR, e assim por diante. Uma única verificação {@code
   * hasRole("VIEWER")} portanto também admite EDITOR, MANAGER e ADMIN.
   */
  @Bean
  public RoleHierarchy roleHierarchy() {
    return RoleHierarchyImpl.withDefaultRolePrefix()
        .role("ADMIN")
        .implies("MANAGER")
        .role("MANAGER")
        .implies("EDITOR")
        .role("EDITOR")
        .implies("VIEWER")
        .build();
  }

  /**
   * Fornece o codificador de senhas BCrypt utilizado em toda a aplicação.
   */
  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  /**
   * Configura a cadeia de filtros de segurança HTTP da aplicação.
   *
   * <p>A aplicação é stateless e usa autenticação JWT. Os fluxos públicos de autenticação,
   * ativação e documentação OpenAPI ficam liberados explicitamente, enquanto qualquer outra rota
   * exige autenticação.
   *
   * @param http                    configuração de segurança HTTP
   * @param jwtAuthenticationFilter filtro responsável pela autenticação JWT
   * @return a cadeia de filtros de segurança configurada
   */
  @Bean
  public SecurityFilterChain securityFilterChain(
      HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter) {
    http.csrf(AbstractHttpConfigurer::disable)
        .cors(cors -> cors.configurationSource(corsConfigurationSource()))
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(HttpMethod.POST, "/password-reset/confirm")
                    .hasAuthority("PASSWORD_RESET")
                    .requestMatchers(HttpMethod.POST, "/password-reset", "/password-reset/verify")
                    .permitAll()
                    .requestMatchers("/auth/**")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/admin/staff/activate")
                    .permitAll()
                    .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                    .permitAll()
                    .requestMatchers("/actuator/health")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    return http.build();
  }

  /**
   * Configura a política de CORS (Cross-Origin Resource Sharing) da aplicação.
   *
   * <p>Apenas requisições originadas da URL configurada do front-end são permitidas. A configuração
   * libera os métodos e cabeçalhos HTTP necessários e habilita credenciais para requisições
   * autenticadas.
   *
   * @return a fonte de configuração CORS aplicada a todos os endpoints da aplicação
   */
  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(List.of(frontendUrl));
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    configuration.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }
}
