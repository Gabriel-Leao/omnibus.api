package br.com.leao.gabriel.omnibus.identity.adapter.in.web.controller;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.EMPLOYEE_CODE;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.HIRED_AT;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.ActivateStaffRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.RegisterStaffRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response.StaffRegistrationResponse;
import br.com.leao.gabriel.omnibus.identity.application.usecase.ActivateStaffUseCase;
import br.com.leao.gabriel.omnibus.identity.application.usecase.RegisterStaffUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffDepartment;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import jakarta.validation.Valid;
import java.lang.reflect.Method;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

@ExtendWith(MockitoExtension.class)
class AdminStaffControllerTest {

  @Mock private RegisterStaffUseCase registerStaffUseCase;
  @Mock private ActivateStaffUseCase activateStaffUseCase;

  private AdminStaffController controller;

  @BeforeEach
  void setUp() {
    controller = new AdminStaffController(registerStaffUseCase, activateStaffUseCase);
  }

  @Test
  @DisplayName("Should register the staff member and answer 201 without exposing any token")
  void shouldRegisterStaff() {
    // given
    var request =
        new RegisterStaffRequest(
            STAFF_NAME,
            STAFF_EMAIL,
            StaffRole.EDITOR,
            EMPLOYEE_CODE,
            StaffDepartment.CATALOG,
            HIRED_AT);

    // when
    ResponseEntity<StaffRegistrationResponse> response = controller.registerStaff(request);

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getBody()).isEqualTo(StaffRegistrationResponse.standard());
    verify(registerStaffUseCase)
        .execute(
            STAFF_NAME,
            STAFF_EMAIL,
            StaffRole.EDITOR,
            EMPLOYEE_CODE,
            StaffDepartment.CATALOG,
            HIRED_AT);
  }

  @Test
  @DisplayName("Should activate the account and answer 204 with an empty body")
  void shouldActivateStaff() {
    // when
    ResponseEntity<Void> response =
        controller.activateStaff(
            new ActivateStaffRequest("activation-token", "Password@123", "Password@123"));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    assertThat(response.getBody()).isNull();
    verify(activateStaffUseCase).execute("activation-token", "Password@123");
  }

  @Test
  @DisplayName("Should restrict staff registration to administrators")
  void shouldRestrictRegistrationToAdministrators() throws NoSuchMethodException {
    // when
    PreAuthorize preAuthorize = registerMethod().getAnnotation(PreAuthorize.class);

    // then
    assertThat(preAuthorize).isNotNull();
    assertThat(preAuthorize.value()).isEqualTo("hasRole('ADMIN')");
  }

  @Test
  @DisplayName("Should leave activation open, because the person has no credentials yet")
  void shouldLeaveActivationOpen() throws NoSuchMethodException {
    // then
    assertThat(activateMethod().getAnnotation(PreAuthorize.class)).isNull();
  }

  @Test
  @DisplayName("Should validate the activation request, including the password confirmation")
  void shouldValidateActivationRequest() throws NoSuchMethodException {
    // then
    assertThat(activateMethod().getParameters()[0].isAnnotationPresent(Valid.class)).isTrue();
  }

  @Test
  @DisplayName("Should validate the staff registration request before reaching the use case")
  void shouldValidateRegistrationRequest() throws NoSuchMethodException {
    // then
    assertThat(registerMethod().getParameters()[0].isAnnotationPresent(Valid.class)).isTrue();
  }

  private static Method registerMethod() throws NoSuchMethodException {
    return AdminStaffController.class.getMethod("registerStaff", RegisterStaffRequest.class);
  }

  private static Method activateMethod() throws NoSuchMethodException {
    return AdminStaffController.class.getMethod("activateStaff", ActivateStaffRequest.class);
  }
}
