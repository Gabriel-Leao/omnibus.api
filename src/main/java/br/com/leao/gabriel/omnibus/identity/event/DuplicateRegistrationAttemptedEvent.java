package br.com.leao.gabriel.omnibus.identity.event;

/**
 * Publicado quando uma tentativa de cadastro usa um e-mail já registrado, para que o titular da
 * conta possa ser notificado.
 *
 * @param email endereço de e-mail que já estava cadastrado
 */
public record DuplicateRegistrationAttemptedEvent(String email) {}
