package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Payload de requisição contendo um endereço de e-mail.
 *
 * @param email endereço de e-mail
 */
@Schema(description = "Request containing an email address")
public record EmailRequest(
    @Schema(description = "Account Email address", example = "user@example.com") @NotBlank @Email
        String email) {}
