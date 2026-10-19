package br.com.leao.gabriel.omnibus.kernel.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

class SecurityConfigTest {

  private static final String FRONTEND_URL = "https://omnibus.example.com";

  private final SecurityConfig config = new SecurityConfig();

  @ParameterizedTest(name = "{0} reaches {1}")
  @DisplayName("Should let each staff role do everything the roles below it can do")
  @CsvSource({
    "ROLE_ADMIN, ROLE_MANAGER",
    "ROLE_ADMIN, ROLE_EDITOR",
    "ROLE_ADMIN, ROLE_VIEWER",
    "ROLE_MANAGER, ROLE_EDITOR",
    "ROLE_MANAGER, ROLE_VIEWER",
    "ROLE_EDITOR, ROLE_VIEWER"
  })
  void shouldInheritLowerRoles(String holder, String inherited) {
    // then
    assertThat(reachableFrom(holder)).contains(inherited);
  }

  @ParameterizedTest(name = "{0} does not reach {1}")
  @DisplayName("Should never let a lower staff role reach a higher one")
  @CsvSource({
    "ROLE_VIEWER, ROLE_EDITOR",
    "ROLE_VIEWER, ROLE_MANAGER",
    "ROLE_VIEWER, ROLE_ADMIN",
    "ROLE_EDITOR, ROLE_MANAGER",
    "ROLE_EDITOR, ROLE_ADMIN",
    "ROLE_MANAGER, ROLE_ADMIN"
  })
  void shouldNotInheritHigherRoles(String holder, String higher) {
    // then
    assertThat(reachableFrom(holder)).doesNotContain(higher);
  }

  @Test
  @DisplayName("Should keep customers away from every staff role")
  void shouldNotGiveCustomersStaffRoles() {
    // then
    assertThat(reachableFrom("ROLE_CUSTOMER")).containsExactly("ROLE_CUSTOMER");
  }

  @Test
  @DisplayName("Should not let a password reset token reach any role")
  void shouldNotGiveRolesToPasswordResetAuthority() {
    // then
    assertThat(reachableFrom("PASSWORD_RESET")).containsExactly("PASSWORD_RESET");
  }

  @Test
  @DisplayName("Should hash passwords with BCrypt")
  void shouldProvideBcryptEncoder() {
    // when
    var encoder = config.passwordEncoder();

    // then
    assertThat(encoder.encode("Password@123")).startsWith("$2");
    assertThat(encoder.matches("Password@123", encoder.encode("Password@123"))).isTrue();
  }

  @Test
  @DisplayName("Should accept cross-origin requests only from the configured frontend")
  void shouldAllowOnlyTheConfiguredFrontendOrigin() {
    // given
    ReflectionTestUtils.setField(config, "frontendUrl", FRONTEND_URL);

    // when
    CorsConfiguration cors =
        ((UrlBasedCorsConfigurationSource) config.corsConfigurationSource())
            .getCorsConfigurations()
            .get("/**");

    // then
    assertThat(cors.getAllowedOrigins()).containsExactly(FRONTEND_URL);
    assertThat(cors.getAllowedHeaders()).containsExactlyInAnyOrder("Authorization", "Content-Type");
    assertThat(cors.getAllowCredentials()).isTrue();
  }

  private Collection<String> reachableFrom(String authority) {
    RoleHierarchy hierarchy = config.roleHierarchy();
    return hierarchy
        .getReachableGrantedAuthorities(List.of(new SimpleGrantedAuthority(authority)))
        .stream()
        .map(GrantedAuthority::getAuthority)
        .toList();
  }
}
