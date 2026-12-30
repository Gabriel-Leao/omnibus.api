package br.com.leao.gabriel.omnibus.identity.event;

/**
 * Publicado quando um administrador cria uma conta de colaborador e o novo usuário precisa
 * confirmá-la por meio de um link de ativação.
 *
 * <p>O evento carrega o token de ativação em texto claro, e não uma URL pronta. O módulo {@code
 * identity} não sabe onde o front-end está hospedado nem qual rota trata a ativação; o módulo
 * {@code notification} é responsável por montar o link.
 *
 * <p>Assim como em {@link OtpIssuedEvent}, {@code subject} e {@code tag} já chegam resolvidos como
 * strings simples, para que listeners fora deste módulo nunca precisem conhecer {@code TokenType}.
 *
 * <p>Apenas o hash do token é persistido na tabela {@code user_tokens}. No entanto, o registro de
 * publicação de eventos do Spring Modulith serializa os eventos publicados na tabela {@code
 * event_publication}, mantendo o valor em texto claro enquanto essa linha existir.
 *
 * @param email   endereço de e-mail do colaborador
 * @param name    nome de exibição do colaborador
 * @param token   token de ativação em texto claro a ser incluído no link
 * @param subject assunto do e-mail de ativação
 * @param tag     rótulo curto identificando a finalidade do e-mail, exibido no corpo
 */
public record StaffVerificationEmailEvent(
    String email, String name, String token, String subject, String tag) {}
