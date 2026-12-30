package br.com.leao.gabriel.omnibus.identity.event;

/**
 * Publicado quando um código de uso único (OTP) é emitido para um cliente e está pronto para envio.
 *
 * <p>{@code subject} e {@code tag} já chegam resolvidos como strings simples — eles vêm de {@code
 * TokenType.getEmailSubject()} / {@code getEmailTag()}, que apenas {@code identity} pode invocar.
 * Listeners fora deste módulo nunca precisam conhecer {@code TokenType}.
 *
 * @param email   endereço de e-mail do destinatário
 * @param name    nome de exibição do destinatário
 * @param code    código OTP em texto claro
 * @param subject assunto do e-mail para a finalidade deste OTP
 * @param tag     rótulo curto identificando a finalidade deste OTP, exibido no corpo do e-mail
 */
public record OtpIssuedEvent(String email, String name, String code, String subject, String tag) {}
