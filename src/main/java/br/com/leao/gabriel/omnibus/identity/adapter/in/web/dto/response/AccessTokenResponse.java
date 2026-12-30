package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Payload de resposta contendo um token de acesso JWT assinado.
 *
 * @param accessToken token de acesso assinado
 */
@Schema(description = "JWT access token")
public record AccessTokenResponse(
    @Schema(description = "JWT token", example = "eyJhbGciOiJIUzI1NiJ9...") String accessToken) {}
