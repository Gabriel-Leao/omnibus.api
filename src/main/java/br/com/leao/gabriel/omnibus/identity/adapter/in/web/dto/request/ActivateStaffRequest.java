package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.passwordmatches.PasswordConfirmable;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.passwordmatches.PasswordMatches;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Represents and validates the data required to activate a staff account.
 *
 * <p>The staff member chooses their own password at this step, because an administrator creates the
 * account without one. The confirmation is checked by {@link PasswordMatches}.
 *
 * @param token           the plain-text activation token received in the email link
 * @param password        the password chosen by the staff member
 * @param confirmPassword the password confirmation, which must equal {@code password}
 */
@PasswordMatches
@Schema(description = "Data required to activate a staff account")
public record ActivateStaffRequest(
    @Schema(description = "Activation token received by email")
        @NotBlank(message = "Token can't be empty")
        String token,
    @Schema(description = "Password", format = "password", minLength = 8, maxLength = 72)
        @NotBlank(message = "Password can't be empty")
        @Size(
            max = 72,
            min = 8,
            message = "Password must have a length between 8 and 72 characters")
        String password,
    @Schema(description = "Password confirmation", format = "password")
        @NotBlank(message = "confirm password can't be empty")
        String confirmPassword)
    implements PasswordConfirmable {}
