package br.com.leao.gabriel.omnibus.kernel.adapter.out.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Faz o parsing e valida tokens JWT emitidos pelo emissor de tokens do módulo {@code identity}.
 */
@Component
public class JwtTokenParser {

  private final SecretKey signingKey;

  /**
   * Cria um parser de tokens JWT usando o segredo de assinatura configurado.
   */
  public JwtTokenParser(@Value("${jwt.secret}") String secret) {
    this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
  }

  /**
   * Faz o parsing do token e retorna suas claims.
   *
   * @param token o JWT a ser analisado
   * @throws JwtException se o token for inválido, malformado ou expirado
   */
  public Claims parseClaims(String token) {
    return Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
  }

  /**
   * Extrai a claim bruta de propósito do token, quando presente.
   *
   * <p>O {@code kernel} trata deliberadamente esse valor como uma string opaca — ele não conhece
   * quais propósitos existem ou o que significam. Chamadores que precisam de significado semântico
   * (ex.: mapear para um enum de domínio) devem fazer essa tradução por conta própria.
   *
   * @param claims as claims do JWT
   * @return o valor bruto da claim de propósito, ou {@code null} se não houver
   */
  public String extractPurpose(Claims claims) {
    return claims.get("purpose", String.class);
  }

  /**
   * Extrai as authorities concedidas pelo token a partir das claims informadas.
   *
   * @param claims as claims do JWT
   * @return as authorities concedidas pelo token, ou uma lista vazia se nenhuma estiver presente
   */
  public List<String> extractAuthorities(Claims claims) {
    List<?> authorities = claims.get("authorities", List.class);

    if (authorities == null) {
      return List.of();
    }

    return authorities.stream().map(Object::toString).toList();
  }
}
