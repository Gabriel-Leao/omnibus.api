package br.com.leao.gabriel.omnibus.identity.domain.port.out;

import br.com.leao.gabriel.omnibus.identity.domain.model.AuthenticatedPrincipal;

/**
 * Port de saída para emissão de tokens de acesso para um principal autenticado.
 *
 * <p>O domínio sabe apenas que um token pode ser emitido — não conhece o formato concreto (JWT,
 * opaco, etc.) nem o mecanismo de assinatura utilizado.
 */
public interface JwtTokenIssuerPort {

  /**
   * Emite um token de acesso assinado representando o principal autenticado informado.
   *
   * @param principal identidade e authorities do usuário autenticado
   * @return um token de acesso assinado e com validade limitada
   */
  String issueAccessToken(AuthenticatedPrincipal principal);

  /**
   * Emite um token de curta duração autorizando a redefinição de senha do usuário informado.
   *
   * @param userId ID do usuário autorizado a redefinir sua senha
   * @return um token de redefinição de senha assinado e com validade limitada
   */
  String issuePasswordResetToken(String userId);
}
