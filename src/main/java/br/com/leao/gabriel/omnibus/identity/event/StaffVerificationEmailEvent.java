package br.com.leao.gabriel.omnibus.identity.event;

/**
 * Published when an administrator has created a staff account and the new staff member must confirm
 * it by following an activation link.
 *
 * <p>The event carries the plain-text activation token rather than a ready-made URL. Identity does
 * not know where the front end is hosted or which route handles activation; the notification module
 * owns that decision and builds the link itself.
 *
 * <p>As with {@link OtpIssuedEvent}, {@code subject} and {@code tag} are already resolved to plain
 * strings, so listeners outside this module never need to know {@code TokenType} exists.
 *
 * <p>Only the hash of the token is stored in the {@code user_tokens} table. Spring Modulith's event
 * publication registry, however, serialises published events into the {@code event_publication}
 * table, so the plain-text value is also kept there for as long as that row is retained.
 *
 * @param email   the staff member's email address
 * @param name    the staff member's display name
 * @param token   the plain-text activation token to embed in the activation link
 * @param subject the email subject line for this activation
 * @param tag     a short label identifying the purpose of the email, shown in its body
 */
public record StaffVerificationEmailEvent(
    String email, String name, String token, String subject, String tag) {}
