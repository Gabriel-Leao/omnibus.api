package br.com.leao.gabriel.omnibus.identity.adapter.in.web.controller;

import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.EmailRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.ResetPasswordRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.VerifyCodeRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response.CustomerRegistrationResponse;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response.PasswordResetTokenResponse;
import br.com.leao.gabriel.omnibus.identity.application.usecase.ResetPasswordUseCase;
import br.com.leao.gabriel.omnibus.identity.application.usecase.SendOtpUseCase;
import br.com.leao.gabriel.omnibus.identity.application.usecase.VerifyPasswordResetUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST para operações de redefinição de senha.
 */
@RestController
@RequestMapping("/password-reset")
@RequiredArgsConstructor
@Tag(name = "Password reset", description = "Password reset flow using OTP")
public class PasswordResetController {

  private final SendOtpUseCase sendOtpUseCase;
  private final VerifyPasswordResetUseCase verifyPasswordResetOtpUseCase;
  private final ResetPasswordUseCase resetPasswordUseCase;

  /**
   * Solicita o envio de um OTP de redefinição de senha para o endereço de e-mail informado.
   *
   * <p>A resposta não revela se existe uma conta associada ao e-mail informado.
   *
   * @param request requisição contendo o endereço de e-mail associado à conta
   */
  @PostMapping()
  @Operation(
      summary = "Requests a password reset",
      description = "Sends an OTP to the email address.")
  @ApiResponse(responseCode = "202", description = "Password reset request accepted")
  public ResponseEntity<CustomerRegistrationResponse> requestPasswordReset(
      @Valid @RequestBody EmailRequest request) {
    sendOtpUseCase.execute(request.email(), TokenType.PASSWORD_RESET);
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(CustomerRegistrationResponse.standard());
  }

  /**
   * Verifica o OTP de redefinição de senha e emite um token temporário para confirmação.
   *
   * @param request requisição de verificação contendo e-mail e OTP
   * @return um token de curta duração autorizando a redefinição de senha
   */
  @PostMapping("/verify")
  @Operation(
      summary = "Validates the password reset code",
      description = "Returns a temporary token to confirm the new password.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Code validated successfully"),
    @ApiResponse(responseCode = "403", description = "Invalid or expired code")
  })
  public ResponseEntity<PasswordResetTokenResponse> verifyPasswordResetOtp(
      @Valid @RequestBody VerifyCodeRequest request) {

    String resetToken = verifyPasswordResetOtpUseCase.execute(request.email(), request.code());

    return ResponseEntity.ok(new PasswordResetTokenResponse(resetToken));
  }

  /**
   * Redefine a senha do usuário autenticado.
   *
   * <p>O usuário deve estar autenticado com um token de redefinição de senha válido emitido após a
   * verificação bem-sucedida do código OTP.
   *
   * @param userId  ID do usuário representado pelo token de redefinição de senha
   * @param request requisição contendo a nova senha
   */
  @PostMapping("/confirm")
  @Operation(summary = "Confirms the new password")
  @SecurityRequirement(name = "bearerAuth")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Password reset successfully"),
    @ApiResponse(responseCode = "403", description = "Invalid or expired password reset token")
  })
  public ResponseEntity<Void> resetPassword(
      @AuthenticationPrincipal String userId, @Valid @RequestBody ResetPasswordRequest request) {

    resetPasswordUseCase.execute(UUID.fromString(userId), request.password());

    return ResponseEntity.noContent().build();
  }
}
