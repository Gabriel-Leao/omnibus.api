package br.com.leao.gabriel.omnibus.identity.event;

/**
 * Publicado quando um colaborador ativa sua conta e deve receber o e-mail de boas-vindas.
 *
 * <p>É o equivalente para colaboradores de {@link CustomerRegisteredEvent}. Só é publicado depois
 * que o colaborador define uma senha e a conta sai do estado de ativação pendente, nunca quando o
 * administrador cria a conta pela primeira vez. Essa etapa anterior é anunciada por {@link
 * StaffVerificationEmailEvent}.
 *
 * @param email endereço de e-mail do colaborador
 * @param name  nome de exibição do colaborador
 */
public record StaffRegisterEvent(String email, String name) {}
