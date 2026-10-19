package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Confirmation returned after an administrator has registered a staff member.
 *
 * <p>The message only states that an activation link has been sent. It never includes the token
 * itself, which reaches the staff member exclusively by email.
 *
 * @param message the confirmation message
 */
public record StaffRegistrationResponse(
    @Schema(description = "Mensagem genérica", example = "It was send a link to your e-mail")
        String message) {

  /**
   * Creates the standard successful registration response.
   *
   * @return a successful registration response
   */
  public static StaffRegistrationResponse standard() {
    return new StaffRegistrationResponse("It was send a link to your e-mail");
  }
}
