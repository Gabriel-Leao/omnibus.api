/**
 * Notification module: delivers messages to users.
 *
 * <p>It listens to events published by other modules, renders the matching email template and sends
 * it asynchronously. Subjects and templates are owned here: other modules only announce what
 * happened and never decide how it is communicated.
 */
@org.springframework.modulith.ApplicationModule
package br.com.leao.gabriel.omnibus.notification;
