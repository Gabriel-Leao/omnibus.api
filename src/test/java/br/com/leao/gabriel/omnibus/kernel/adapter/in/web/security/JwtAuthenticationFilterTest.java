package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.security;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.leao.gabriel.omnibus.identity.adapter.out.security.JwtJwtTokenIssuerAdapter;
import br.com.leao.gabriel.omnibus.identity.domain.model.AuthenticatedPrincipal;
import br.com.leao.gabriel.omnibus.kernel.adapter.out.security.JwtTokenParser;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {

  private static final String SECRET = "test-secret-that-is-long-enough-for-hs256-signing-key";
  private static final String OTHER_SECRET = "another-secret-that-is-long-enough-for-hs256-signing";
  private static final AuthenticatedPrincipal CUSTOMER =
      new AuthenticatedPrincipal("user-id", "user@example.com", Set.of("ROLE_CUSTOMER"));

  private final JwtJwtTokenIssuerAdapter issuer = new JwtJwtTokenIssuerAdapter(SECRET, 30, 15);
  private final JwtAuthenticationFilter filter =
      new JwtAuthenticationFilter(new JwtTokenParser(SECRET));

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  @Test
  @DisplayName("Should authenticate the caller with the subject and authorities of a valid token")
  void shouldAuthenticateValidBearerToken() throws Exception {
    // when
    AtomicInteger chainCalls = run("Bearer " + issuer.issueAccessToken(CUSTOMER));

    // then
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    assertThat(authentication.getName()).isEqualTo("user-id");
    assertThat(authentication.getAuthorities())
        .extracting("authority")
        .containsExactly("ROLE_CUSTOMER");
    assertThat(chainCalls.get()).isEqualTo(1);
  }

  @Test
  @DisplayName("Should leave the caller anonymous when there is no Authorization header")
  void shouldStayAnonymousWithoutHeader() throws Exception {
    // when
    AtomicInteger chainCalls = run(null);

    // then
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    assertThat(chainCalls.get()).isEqualTo(1);
  }

  @Test
  @DisplayName("Should ignore credentials that are not a bearer token")
  void shouldIgnoreNonBearerScheme() throws Exception {
    // when
    run("Basic dXNlcjpwYXNz");

    // then
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  @DisplayName("Should stay anonymous and keep the chain going for a malformed token")
  void shouldStayAnonymousForMalformedToken() throws Exception {
    // when
    AtomicInteger chainCalls = run("Bearer not.a.jwt");

    // then
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    assertThat(chainCalls.get()).isEqualTo(1);
  }

  @Test
  @DisplayName("Should stay anonymous for an expired token")
  void shouldStayAnonymousForExpiredToken() throws Exception {
    // given
    String expired = new JwtJwtTokenIssuerAdapter(SECRET, -1, -1).issueAccessToken(CUSTOMER);

    // when
    run("Bearer " + expired);

    // then
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  @DisplayName("Should stay anonymous for a token signed with another secret")
  void shouldStayAnonymousForForgedToken() throws Exception {
    // given
    String forged = new JwtJwtTokenIssuerAdapter(OTHER_SECRET, 30, 15).issueAccessToken(CUSTOMER);

    // when
    run("Bearer " + forged);

    // then
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  @DisplayName("Should authenticate a valid password reset token with only the reset authority")
  void shouldAuthenticateValidPasswordResetToken() throws Exception {
    // when
    run("Bearer " + issuer.issuePasswordResetToken("user-id"));

    // then
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    assertThat(authentication).isNotNull();
    assertThat(authentication.getAuthorities())
        .extracting("authority")
        .containsExactly("PASSWORD_RESET");
  }

  @Test
  @DisplayName("Should reject a token that claims the reset authority with another purpose")
  void shouldRejectResetAuthorityWithMismatchedPurpose() throws Exception {
    // given
    String tampered = signedToken("SOMETHING_ELSE", List.of("PASSWORD_RESET"));

    // when
    run("Bearer " + tampered);

    // then
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  @Test
  @DisplayName("Should reject a token that claims the reset authority without any purpose")
  void shouldRejectResetAuthorityWithoutPurpose() throws Exception {
    // given
    String tampered = signedToken(null, List.of("PASSWORD_RESET"));

    // when
    run("Bearer " + tampered);

    // then
    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }

  private AtomicInteger run(String authorizationHeader) throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    if (authorizationHeader != null) {
      request.addHeader("Authorization", authorizationHeader);
    }
    AtomicInteger chainCalls = new AtomicInteger();
    filter.doFilter(
        request, new MockHttpServletResponse(), (req, res) -> chainCalls.incrementAndGet());
    return chainCalls;
  }

  private String signedToken(String purpose, List<String> authorities) {
    SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    Instant now = Instant.now();
    JwtBuilder builder =
        Jwts.builder()
            .subject("user-id")
            .claim("authorities", authorities)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(15, ChronoUnit.MINUTES)));
    if (purpose != null) {
      builder.claim("purpose", purpose);
    }
    return builder.signWith(key).compact();
  }
}
