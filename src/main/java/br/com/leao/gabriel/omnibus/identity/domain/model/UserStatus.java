package br.com.leao.gabriel.omnibus.identity.domain.model;

/**
 * Define os status do ciclo de vida das contas de usuário.
 */
public enum UserStatus {
  ACTIVE,
  PENDING_ACTIVATION,
  PENDING_DELETION,
  SUSPENDED,
  BANNED
}
