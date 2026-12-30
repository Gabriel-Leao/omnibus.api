package br.com.leao.gabriel.omnibus.identity.adapter.in.web.controller;

import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.LoginRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.RegisterCustomerRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.ResendActivationCodeRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.VerifyCodeRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response.AccessTokenResponse;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response.CustomerRegistrationResponse;
import br.com.leao.gabriel.omnibus.identity.application.usecase.ActivateAccountUseCase;
import br.com.leao.gabriel.omnibus.identity.application.usecase.LoginUseCase;
import br.com.leao.gabriel.omnibus.identity.application.usecase.RegisterCustomerUseCase;
import br.com.leao.gabriel.omnibus.identity.application.usecase.SendOtpUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Trata os endpoints de autenticação e cadastro de clientes.
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Login, registration, and account activation")
public class AuthController {

  private final RegisterCustomerUseCase registerCustomerUseCase;
  private final LoginUseCase loginUseCase;
  private final ActivateAccountUseCase activateAccountUseCase;
  private final SendOtpUseCase sendOtpUseCase;

  /**
   * Autentica um cliente ou colaborador e emite um token de acesso JWT.
   *
   * @param request credenciais de login
   * @return {@code 200 OK} com o token de acesso emitido
   */
  @PostMapping("/login")
  @Operation(summary = "Authenticates a user", description = "Returns a JWT access token.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Authentication successful"),
    @ApiResponse(responseCode = "403", description = "Invalid credentials")
  })
  public ResponseEntity<AccessTokenResponse> login(@Valid @RequestBody LoginRequest request) {
    String accessToken = loginUseCase.execute(request.email(), request.password());
    return ResponseEntity.ok(new AccessTokenResponse(accessToken));
  }

  /**
   * Aceita uma solicitação de cadastro. A resposta é intencionalmente idêntica quer o e-mail já
   * esteja cadastrado ou não, prevenindo enumeração de usuários; o resultado real é comunicado
   * exclusivamente por e-mail.
   *
   * @param requestData dados de cadastro já validados por Bean Validation
   * @return {@code 202 Accepted} com mensagem genérica de confirmação
   */
  @PostMapping("/register")
  @Operation(
      summary = "Requests customer registration",
      description = "Sends an activation code to the provided email address.")
  @ApiResponse(responseCode = "202", description = "Registration request accepted")
  public ResponseEntity<CustomerRegistrationResponse> register(
      @Valid @RequestBody RegisterCustomerRequest requestData) {
    registerCustomerUseCase.execute(
        requestData.name(),
        requestData.email(),
        requestData.password(),
        requestData.birthDate(),
        requestData.photoUrl());
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(CustomerRegistrationResponse.standard());
  }

  /**
   * Ativa uma conta de cliente usando o código de uso único enviado por e-mail no cadastro.
   *
   * @param request e-mail e código de verificação
   * @return {@code 200 OK} com o token de acesso emitido
   */
  @PostMapping("/activate")
  @Operation(
      summary = "Activates an account",
      description = "Validates the code received by email.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Account activated successfully"),
    @ApiResponse(responseCode = "403", description = "Invalid or expired code")
  })
  public ResponseEntity<AccessTokenResponse> activate(
      @Valid @RequestBody VerifyCodeRequest request) {
    var accessToken = activateAccountUseCase.execute(request.email(), request.code());
    return ResponseEntity.ok(new AccessTokenResponse(accessToken));
  }

  /**
   * Reenvia o código de ativação de conta para o endereço de e-mail informado.
   *
   * <p>A resposta é intencionalmente idêntica independentemente de o e-mail estar associado a um
   * cliente, prevenindo enumeração de usuários; o resultado real é comunicado exclusivamente por
   * e-mail.
   *
   * @param request endereço de e-mail para o qual o código deve ser reenviado, já validado por Bean
   *                Validation
   * @return {@code 202 Accepted} com mensagem genérica de confirmação
   */
  @PostMapping("/resend-activation")
  @Operation(summary = "Resends the account activation code")
  @ApiResponse(responseCode = "202", description = "Resend request accepted")
  public ResponseEntity<CustomerRegistrationResponse> resend(
      @Valid @RequestBody ResendActivationCodeRequest request) {
    sendOtpUseCase.execute(request.email(), TokenType.ACCOUNT_ACTIVATION);
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(CustomerRegistrationResponse.standard());
  }
}
