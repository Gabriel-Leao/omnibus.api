package br.com.leao.gabriel.omnibus.identity.adapter.in.web.controller;

import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.ActivateStaffRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.RegisterStaffRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response.StaffRegistrationResponse;
import br.com.leao.gabriel.omnibus.identity.application.usecase.ActivateStaffUseCase;
import br.com.leao.gabriel.omnibus.identity.application.usecase.RegisterStaffUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Trata os endpoints administrativos de colaboradores: cadastro e ativação de contas de staff.
 *
 * <p>O cadastro é restrito a administradores. A ativação é deliberadamente aberta a chamadores não
 * autenticados, pois a pessoa ainda não possui credenciais; a única prova exigida é o token de uso
 * único entregue por e-mail.
 */
@RestController
@RequestMapping("admin/staff")
@RequiredArgsConstructor
@Tag(name = "Admin staff", description = "Register and staff activation")
public class AdminStaffController {

  private final RegisterStaffUseCase registerStaffUseCase;
  private final ActivateStaffUseCase activateStaffUseCase;

  /**
   * Cadastra um colaborador em nome de um administrador.
   *
   * <p>A conta é criada sem senha, no estado de ativação pendente, e um link de ativação é enviado
   * por e-mail ao novo colaborador. O acesso é limitado a chamadores com o papel {@code ADMIN},
   * garantido por {@code @PreAuthorize}.
   *
   * @param registerStaffRequest dados do colaborador
   * @return {@code 201 Created} com uma mensagem de confirmação
   */
  @PreAuthorize("hasRole('ADMIN')")
  @PostMapping("/register")
  public ResponseEntity<StaffRegistrationResponse> registerStaff(
      @Valid @RequestBody RegisterStaffRequest registerStaffRequest) {

    registerStaffUseCase.execute(
        registerStaffRequest.name(),
        registerStaffRequest.email(),
        registerStaffRequest.role(),
        registerStaffRequest.employeeCode(),
        registerStaffRequest.department(),
        registerStaffRequest.hiredAt());

    return ResponseEntity.status(HttpStatus.CREATED).body(StaffRegistrationResponse.standard());
  }

  /**
   * Ativa uma conta de colaborador usando o token recebido por e-mail e define sua senha.
   *
   * <p>O token é de uso único. Um token desconhecido, expirado, já utilizado ou não pertencente a
   * um colaborador é rejeitado com {@code InvalidActivationTokenException}, com a mesma mensagem em
   * todos os casos para não revelar o motivo específico.
   *
   * @param request o token de ativação junto com a senha escolhida e sua confirmação
   * @return {@code 204 No Content} quando a conta for ativada
   */
  @PostMapping("/activate")
  @Operation(
      summary = "Activates a staff account",
      description = "Validates the token received by email and sets the staff password.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Account activated successfully"),
    @ApiResponse(responseCode = "400", description = "Invalid or expired token")
  })
  public ResponseEntity<Void> activateStaff(@Valid @RequestBody ActivateStaffRequest request) {
    activateStaffUseCase.execute(request.token(), request.password());
    return ResponseEntity.noContent().build();
  }
}
