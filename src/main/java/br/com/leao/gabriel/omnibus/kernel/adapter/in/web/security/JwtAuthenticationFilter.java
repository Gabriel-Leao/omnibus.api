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
 * Adaptador de entrada que intercepta cada requisição, extrai um JWT do cabeçalho {@code
 * Authorization} (quando presente), valida o token e popula o {@link SecurityContextHolder} para
 * que checagens de autorização posteriores (ex.: {@code @PreAuthorize}) tenham acesso à identidade
 * e às authorities do chamador.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private static final String BEARER_PREFIX = "Bearer ";

  private final JwtTokenParser tokenParser;

  /**
   * Cria o filtro de autenticação JWT com o parser de tokens fornecido.
   */
  public JwtAuthenticationFilter(JwtTokenParser tokenParser) {
    this.tokenParser = tokenParser;
  }

  /**
   * Autentica a requisição a partir do token bearer, quando presente, e prossegue com a cadeia de
   * filtros.
   *
   * <p>Um token inválido, expirado ou malformado limpa o contexto de segurança em vez de rejeitar a
   * requisição aqui. Se um chamador anônimo pode ou não acessar o endpoint é decidido depois, pelas
   * regras de autorização.
   *
   * <p>Um token que carrega a authority {@code PASSWORD_RESET} também precisa declarar a claim de
   * propósito correspondente; caso contrário, é tratado como inválido.
   *
   * @param request     a requisição HTTP recebida
   * @param response    a resposta HTTP
   * @param filterChain o restante da cadeia de filtros
   * @throws ServletException se o restante da cadeia falhar
   * @throws IOException se ocorrer erro de E/S ao processar a requisição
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
