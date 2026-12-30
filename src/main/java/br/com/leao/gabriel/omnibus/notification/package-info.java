/**
 * Módulo de notificações: entrega mensagens aos usuários.
 *
 * <p>Escuta eventos publicados por outros módulos, renderiza o template de e-mail correspondente e
 * o envia de forma assíncrona. Assuntos e templates pertencem a este módulo: os demais apenas
 * anunciam o que aconteceu e nunca decidem como a comunicação será feita.
 */
@org.springframework.modulith.ApplicationModule
package br.com.leao.gabriel.omnibus.notification;
