package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Payload de requisição para reenvio de um código OTP por e-mail.
 *
 * @param email endereço de e-mail do cliente
 */
@Schema(description = "Request to resend the account activation code")
public record ResendActivationCodeRequest(
    @Schema(description = "Account Email address", example = "user@example.com") @NotBlank @Email
        String email) {}
