package br.com.leao.gabriel.omnibus.identity.event;

/**
 * Publicado quando um cliente ativa sua conta e deve receber o e-mail de boas-vindas.
 *
 * @param email endereço de e-mail do cliente
 * @param name  nome de exibição do cliente
 */
public record CustomerRegisteredEvent(String email, String name) {}
