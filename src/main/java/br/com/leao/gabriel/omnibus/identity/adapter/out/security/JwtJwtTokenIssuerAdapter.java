package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import br.com.leao.gabriel.omnibus.identity.domain.model.AuthenticatedPrincipal;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.JwtTokenIssuerPort;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Emite tokens JWT assinados usando HMAC-SHA256.
 */
@Component
public class JwtJwtTokenIssuerAdapter implements JwtTokenIssuerPort {

  private final SecretKey signingKey;
  private final long accessExpirationMinutes;
  private final long passwordResetExpirationMinutes;

  /**
   * Cria o emissor de tokens JWT com as propriedades de assinatura configuradas.
   *
   * @param secret                         segredo usado para assinar os JWTs
   * @param accessExpirationMinutes        tempo de vida do token de acesso em minutos
   * @param passwordResetExpirationMinutes tempo de vida do token de redefinição de senha em minutos
   */
  public JwtJwtTokenIssuerAdapter(
      @Value("${jwt.secret}") String secret,
      @Value("${jwt.access-token-expiration-minutes}") long accessExpirationMinutes,
      @Value("${jwt.password-reset-expiration-minutes}") long passwordResetExpirationMinutes) {

    this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.accessExpirationMinutes = accessExpirationMinutes;
    this.passwordResetExpirationMinutes = passwordResetExpirationMinutes;
  }

  /**
   * Emite um token de acesso para um principal autenticado.
   *
   * @param principal identidade e authorities do usuário autenticado
   * @return um token de acesso assinado
   */
  @Override
  public String issueAccessToken(AuthenticatedPrincipal principal) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(principal.id())
        .claim("email", principal.email())
        .claim("authorities", principal.authorities())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(accessExpirationMinutes, ChronoUnit.MINUTES)))
        .signWith(signingKey)
        .compact();
  }

  /**
   * Emite um token de curta duração para redefinição de senha.
   *
   * @param userId ID do usuário autorizado a redefinir a senha
   * @return um token temporário assinado para redefinição de senha
   */
  @Override
  public String issuePasswordResetToken(String userId) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(userId)
        .claim("purpose", TokenType.PASSWORD_RESET)
        .claim("authorities", List.of("PASSWORD_RESET"))
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(passwordResetExpirationMinutes, ChronoUnit.MINUTES)))
        .signWith(signingKey)
        .compact();
  }
}
