package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.security;

import br.com.leao.gabriel.omnibus.kernel.adapter.out.security.JwtTokenParser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Inbound adapter that intercepts every request and extracts a JWT from the {@code Authorization}
 * header (if present), validates it, and populates the {@link SecurityContextHolder} so downstream
 * authorisation checks (e.g. {@code @PreAuthorize}) have access to the caller's identity and
 * authorities.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtTokenParser tokenParser;

  /**
   * Creates the JWT authentication filter with the supplied token parser.
   */
  public JwtAuthenticationFilter(JwtTokenParser tokenParser) {
    this.tokenParser = tokenParser;
  }

  /**
   * Authenticates the request from its bearer token, when one is present, and then continues the
   * filter chain.
   *
   * <p>An invalid, expired or malformed token clears the security context instead of rejecting the
   * request here. Whether an anonymous caller may reach the endpoint is decided later, by the
   * authorisation rules.
   *
   * <p>A token that carries the {@code PASSWORD_RESET} authority must also declare the matching
   * purpose claim; otherwise it is treated as invalid.
   *
   * @param request     the incoming HTTP request
   * @param response    the HTTP response
   * @param filterChain the remaining filter chain
   * @throws ServletException if the remaining chain fails
   * @throws IOException if an I/O error occurs while processing the request
   */
  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain)
      throws ServletException, IOException {
    String header = request.getHeader("Authorization");

    if (header != null && header.startsWith(BEARER_PREFIX)) {
      String token = header.substring(BEARER_PREFIX.length());
      try {
        authenticate(token);
      } catch (JwtException ex) {
        SecurityContextHolder.clearContext();
      }
    }

    filterChain.doFilter(request, response);
  }

  private void authenticate(String token) {
    Claims claims = tokenParser.parseClaims(token);

    List<String> authorities = tokenParser.extractAuthorities(claims);

    if (authorities.contains("PASSWORD_RESET")) {
      String purpose = tokenParser.extractPurpose(claims);

      if (!"PASSWORD_RESET".equals(purpose)) {
        throw new JwtException("Invalid token purpose");
      }
    }

    var grantedAuthorities = authorities.stream().map(SimpleGrantedAuthority::new).toList();

    var authentication =
        new UsernamePasswordAuthenticationToken(claims.getSubject(), null, grantedAuthorities);

    SecurityContextHolder.getContext().setAuthentication(authentication);
  }
}
