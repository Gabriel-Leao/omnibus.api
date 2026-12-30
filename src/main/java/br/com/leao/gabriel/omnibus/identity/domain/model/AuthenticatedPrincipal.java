package br.com.leao.gabriel.omnibus.identity.domain.model;

import java.util.Set;

/**
 * Representa a identidade e as authorities de um usuário autenticado com sucesso, de forma
 * independente de como a autenticação foi realizada ou de como o token resultante é emitido.
 *
 * <p>É desacoplado intencionalmente do {@code UserDetails} do Spring Security para que as camadas
 * de domínio e aplicação nunca dependam de um framework de segurança específico.
 */
public record AuthenticatedPrincipal(String id, String email, Set<String> authorities) {}
