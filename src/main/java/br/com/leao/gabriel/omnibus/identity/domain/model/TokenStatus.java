package br.com.leao.gabriel.omnibus.identity.domain.model;

/**
 * Representa o status do ciclo de vida de um token de usuário.
 */
public enum TokenStatus {
  ACTIVE,
  USED,
  REVOKED,
  EXPIRED
}
