package br.com.leao.gabriel.omnibus.identity.event;

/**
 * Published when a staff member has activated their account and should receive a welcome
 * confirmation.
 *
 * <p>This is the staff counterpart of {@link CustomerRegisteredEvent}. It is published only after
 * the staff member has chosen a password and the account has left the pending activation state,
 * never when an administrator first creates the account. That earlier step is announced by {@link
 * StaffVerificationEmailEvent}.
 *
 * @param email the staff member's email address
 * @param name  the staff member's display name
 */
public record StaffRegisterEvent(String email, String name) {}
