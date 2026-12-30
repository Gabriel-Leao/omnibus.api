package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.passwordmatches.PasswordConfirmable;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.validation.passwordmatches.PasswordMatches;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Representa e valida os dados necessários para ativar uma conta de colaborador.
 *
 * <p>O colaborador escolhe a própria senha nesta etapa, pois o administrador cria a conta sem
 * senha. A confirmação é verificada por {@link PasswordMatches}.
 *
 * @param token           token de ativação em texto claro recebido no link do e-mail
 * @param password        senha escolhida pelo colaborador
 * @param confirmPassword confirmação da senha, que deve ser igual a {@code password}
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
