package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Payload de requisição para autenticação com e-mail e senha.
 *
 * @param email    endereço de e-mail do usuário
 * @param password senha do usuário
 */
@Schema(description = "Authentication credentials")
public record LoginRequest(
    @Schema(description = "Account Email address", example = "user@example.com") @NotBlank @Email
        String email,
    @Schema(description = "Account password", example = "Password@123", format = "password")
        @NotBlank
        String password) {}
