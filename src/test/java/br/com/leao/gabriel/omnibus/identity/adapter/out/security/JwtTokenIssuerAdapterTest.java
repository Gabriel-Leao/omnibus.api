package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.leao.gabriel.omnibus.identity.domain.model.AuthenticatedPrincipal;
import br.com.leao.gabriel.omnibus.kernel.adapter.out.security.JwtTokenParser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.WeakKeyException;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JwtTokenIssuerAdapterTest {

  private static final String SECRET = "test-secret-that-is-long-enough-for-hs256-signing-key";
  private static final String OTHER_SECRET = "another-secret-that-is-long-enough-for-hs256-signing";
  private static final long ACCESS_MINUTES = 30;
  private static final long RESET_MINUTES = 5;
  private static final Duration TOLERANCE = Duration.ofSeconds(5);
  private static final AuthenticatedPrincipal PRINCIPAL =
      new AuthenticatedPrincipal("user-id", "user@example.com", Set.of("ROLE_ADMIN"));

  private final JwtJwtTokenIssuerAdapter issuer =
      new JwtJwtTokenIssuerAdapter(SECRET, ACCESS_MINUTES, RESET_MINUTES);
  private final JwtTokenParser parser = new JwtTokenParser(SECRET);

  @Test
  @DisplayName("Should carry the subject, email and authorities of the principal")
  void shouldCarryPrincipalInAccessToken() {
    // when
    Claims claims = parser.parseClaims(issuer.issueAccessToken(PRINCIPAL));

    // then
    assertThat(claims.getSubject()).isEqualTo("user-id");
    assertThat(claims.get("email", String.class)).isEqualTo("user@example.com");
    assertThat(parser.extractAuthorities(claims)).containsExactly("ROLE_ADMIN");
  }

  @Test
  @DisplayName("Should make the access token expire after the configured time")
  void shouldExpireAccessTokenAfterConfiguredTime() {
    // given
    Instant before = Instant.now();

    // when
    Claims claims = parser.parseClaims(issuer.issueAccessToken(PRINCIPAL));

    // then
    assertThat(claims.getExpiration().toInstant())
        .isBetween(
            before.plus(Duration.ofMinutes(ACCESS_MINUTES)).minus(TOLERANCE),
            Instant.now().plus(Duration.ofMinutes(ACCESS_MINUTES)).plus(TOLERANCE));
  }

  @Test
  @DisplayName("Should not mark an access token as a password reset token")
  void shouldNotGrantPasswordResetAuthorityToAccessToken() {
    // when
    Claims claims = parser.parseClaims(issuer.issueAccessToken(PRINCIPAL));

    // then
    assertThat(parser.extractPurpose(claims)).isNull();
    assertThat(parser.extractAuthorities(claims)).doesNotContain("PASSWORD_RESET");
  }

  @Test
  @DisplayName("Should restrict the password reset token to the reset purpose and authority")
  void shouldRestrictPasswordResetToken() {
    // when
    Claims claims = parser.parseClaims(issuer.issuePasswordResetToken("user-id"));

    // then
    assertThat(claims.getSubject()).isEqualTo("user-id");
    assertThat(parser.extractPurpose(claims)).isEqualTo("PASSWORD_RESET");
    assertThat(parser.extractAuthorities(claims)).containsExactly("PASSWORD_RESET");
    assertThat(claims.get("email")).isNull();
  }

  @Test
  @DisplayName("Should make the password reset token live much shorter than an access token")
  void shouldExpirePasswordResetTokenQuickly() {
    // given
    Instant before = Instant.now();

    // when
    Claims claims = parser.parseClaims(issuer.issuePasswordResetToken("user-id"));

    // then
    assertThat(claims.getExpiration().toInstant())
        .isBetween(
            before.plus(Duration.ofMinutes(RESET_MINUTES)).minus(TOLERANCE),
            Instant.now().plus(Duration.ofMinutes(RESET_MINUTES)).plus(TOLERANCE));
  }

  @Test
  @DisplayName("Should issue tokens that are rejected once expired")
  void shouldIssueTokensThatExpire() {
    // given
    JwtJwtTokenIssuerAdapter alreadyExpired = new JwtJwtTokenIssuerAdapter(SECRET, -1, -1);

    // when / then
    assertThatThrownBy(() -> parser.parseClaims(alreadyExpired.issueAccessToken(PRINCIPAL)))
        .isInstanceOf(JwtException.class);
    assertThatThrownBy(() -> parser.parseClaims(alreadyExpired.issuePasswordResetToken("user-id")))
        .isInstanceOf(JwtException.class);
  }

  @Test
  @DisplayName("Should sign tokens so that a parser with another secret rejects them")
  void shouldSignTokens() {
    // given
    JwtTokenParser foreignParser = new JwtTokenParser(OTHER_SECRET);

    // when / then
    assertThatThrownBy(() -> foreignParser.parseClaims(issuer.issueAccessToken(PRINCIPAL)))
        .isInstanceOf(JwtException.class);
  }

  @Test
  @DisplayName("Should refuse to start with a signing secret that is too short")
  void shouldRejectWeakSecret() {
    // when / then
    assertThatThrownBy(() -> new JwtJwtTokenIssuerAdapter("short", 30, 5))
        .isInstanceOf(WeakKeyException.class);
  }
}
