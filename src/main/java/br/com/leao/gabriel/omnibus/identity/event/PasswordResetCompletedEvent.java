package br.com.leao.gabriel.omnibus.identity.event;

/**
 * Publicado após a senha de um cliente ter sido alterada com sucesso pelo fluxo de redefinição de
 * senha, para notificar o titular da conta.
 *
 * @param email endereço de e-mail do cliente cuja senha foi redefinida
 */
public record PasswordResetCompletedEvent(String email) {}
