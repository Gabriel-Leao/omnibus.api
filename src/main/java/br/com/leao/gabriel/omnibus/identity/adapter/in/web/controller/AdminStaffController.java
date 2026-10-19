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
 * Handles the staff administration endpoints: registering staff accounts and activating them.
 *
 * <p>Registration is restricted to administrators. Activation is deliberately open to
 * unauthenticated callers, because the person activating the account has no credentials yet; the
 * only proof required is the single-use token delivered by email.
 */
@RestController
@RequestMapping("admin/staff")
@RequiredArgsConstructor
@Tag(name = "Admin staff", description = "Register and staff activation")
public class AdminStaffController {

  private final RegisterStaffUseCase registerStaffUseCase;
  private final ActivateStaffUseCase activateStaffUseCase;

  /**
   * Registers a staff member on behalf of an administrator.
   *
   * <p>The account is created without a password, in the pending activation state, and an
   * activation link is emailed to the new staff member. Access is limited to callers holding the
   * {@code ADMIN} role, enforced by {@code @PreAuthorize}.
   *
   * @param registerStaffRequest the staff member's data
   * @return {@code 201 Created} with a confirmation message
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
   * Activates a staff account using the token received by email and sets its password.
   *
   * <p>The token is single use. An unknown, expired, already used or non-staff token is rejected
   * with an {@code InvalidActivationTokenException}, with the same message in every case so that
   * the response does not reveal which one applied.
   *
   * @param request the activation token together with the chosen password and its confirmation
   * @return {@code 204 No Content} when the account has been activated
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
