package br.com.leao.gabriel.omnibus.identity.adapter.in.web.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidCredentialsException;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

  private static final String EMAIL = "maria@example.com";
  private static final String PASSWORD = "Password@123";
  private static final String ACCESS_TOKEN = "access-token";

  @Mock private RegisterCustomerUseCase registerCustomerUseCase;
  @Mock private LoginUseCase loginUseCase;
  @Mock private ActivateAccountUseCase activateAccountUseCase;
  @Mock private SendOtpUseCase sendOtpUseCase;

  private AuthController controller;

  @BeforeEach
  void setUp() {
    controller =
        new AuthController(
            registerCustomerUseCase, loginUseCase, activateAccountUseCase, sendOtpUseCase);
  }

  @Test
  @DisplayName("Should answer 200 with the access token when the login succeeds")
  void shouldReturnAccessTokenOnLogin() {
    // given
    when(loginUseCase.execute(EMAIL, PASSWORD)).thenReturn(ACCESS_TOKEN);

    // when
    ResponseEntity<AccessTokenResponse> response =
        controller.login(new LoginRequest(EMAIL, PASSWORD));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody().accessToken()).isEqualTo(ACCESS_TOKEN);
  }

  @Test
  @DisplayName("Should let a login failure reach the exception handler")
  void shouldPropagateLoginFailure() {
    // given
    when(loginUseCase.execute(EMAIL, PASSWORD)).thenThrow(new InvalidCredentialsException());

    // when / then
    assertThatThrownBy(() -> controller.login(new LoginRequest(EMAIL, PASSWORD)))
        .isInstanceOf(InvalidCredentialsException.class);
  }

  @Test
  @DisplayName("Should answer 202 with the generic message and pass the signup data on")
  void shouldAcceptRegistration() {
    // given
    LocalDate birthDate = LocalDate.of(1990, 1, 1);
    var request =
        new RegisterCustomerRequest(
            "Maria Silva", EMAIL, PASSWORD, PASSWORD, birthDate, "https://example.com/p.jpg");

    // when
    ResponseEntity<CustomerRegistrationResponse> response = controller.register(request);

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    assertThat(response.getBody()).isEqualTo(CustomerRegistrationResponse.standard());
    verify(registerCustomerUseCase)
        .execute("Maria Silva", EMAIL, PASSWORD, birthDate, "https://example.com/p.jpg");
  }

  @Test
  @DisplayName("Should answer 200 with the access token when the account is activated")
  void shouldActivateAccount() {
    // given
    when(activateAccountUseCase.execute(EMAIL, "123456")).thenReturn(ACCESS_TOKEN);

    // when
    ResponseEntity<AccessTokenResponse> response =
        controller.activate(new VerifyCodeRequest(EMAIL, "123456"));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody().accessToken()).isEqualTo(ACCESS_TOKEN);
  }

  @Test
  @DisplayName("Should resend the activation code and answer 202 with the generic message")
  void shouldResendActivationCode() {
    // when
    ResponseEntity<CustomerRegistrationResponse> response =
        controller.resend(new ResendActivationCodeRequest(EMAIL));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    assertThat(response.getBody()).isEqualTo(CustomerRegistrationResponse.standard());
    verify(sendOtpUseCase).execute(EMAIL, TokenType.ACCOUNT_ACTIVATION);
  }
}
