package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Payload de resposta contendo um token JWT temporário para redefinição de senha.
 *
 * @param passwordResetToken token de redefinição de senha assinado
 */
@Schema(description = "Token JWT temporário para redefinir a senha")
public record PasswordResetTokenResponse(
    @Schema(description = "Token de recuperação", example = "eyJhbGciOiJIUzI1NiJ9...")
        String passwordResetToken) {}
