package br.com.leao.gabriel.omnibus.identity.adapter.in.web.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.EmailRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.ResetPasswordRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request.VerifyCodeRequest;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response.CustomerRegistrationResponse;
import br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response.PasswordResetTokenResponse;
import br.com.leao.gabriel.omnibus.identity.application.usecase.ResetPasswordUseCase;
import br.com.leao.gabriel.omnibus.identity.application.usecase.SendOtpUseCase;
import br.com.leao.gabriel.omnibus.identity.application.usecase.VerifyPasswordResetUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class PasswordResetControllerTest {

  private static final String EMAIL = "maria@example.com";
  private static final String NEW_PASSWORD = "NewPassword@123";

  @Mock private SendOtpUseCase sendOtpUseCase;
  @Mock private VerifyPasswordResetUseCase verifyPasswordResetUseCase;
  @Mock private ResetPasswordUseCase resetPasswordUseCase;

  private PasswordResetController controller;

  @BeforeEach
  void setUp() {
    controller =
        new PasswordResetController(
            sendOtpUseCase, verifyPasswordResetUseCase, resetPasswordUseCase);
  }

  @Test
  @DisplayName("Should request a password reset code and answer 202 with the generic message")
  void shouldRequestPasswordResetCode() {
    // when
    ResponseEntity<CustomerRegistrationResponse> response =
        controller.requestPasswordReset(new EmailRequest(EMAIL));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
    assertThat(response.getBody()).isEqualTo(CustomerRegistrationResponse.standard());
    verify(sendOtpUseCase).execute(EMAIL, TokenType.PASSWORD_RESET);
  }

  @Test
  @DisplayName("Should answer 200 with the reset token when the code is verified")
  void shouldVerifyResetCode() {
    // given
    when(verifyPasswordResetUseCase.execute(EMAIL, "123456")).thenReturn("reset-token");

    // when
    ResponseEntity<PasswordResetTokenResponse> response =
        controller.verifyPasswordResetOtp(new VerifyCodeRequest(EMAIL, "123456"));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody().passwordResetToken()).isEqualTo("reset-token");
  }

  @Test
  @DisplayName("Should reset the password of the user identified by the reset token")
  void shouldResetPassword() {
    // given
    UUID userId = UUID.randomUUID();

    // when
    ResponseEntity<Void> response =
        controller.resetPassword(
            userId.toString(), new ResetPasswordRequest(NEW_PASSWORD, NEW_PASSWORD));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    assertThat(response.getBody()).isNull();
    verify(resetPasswordUseCase).execute(userId, NEW_PASSWORD);
  }

  @Test
  @DisplayName("Should not reset anything when the token subject is not a valid user id")
  void shouldNotResetWhenSubjectIsNotAUuid() {
    // when / then
    assertThatThrownBy(
            () ->
                controller.resetPassword(
                    "not-a-uuid", new ResetPasswordRequest(NEW_PASSWORD, NEW_PASSWORD)))
        .isInstanceOf(IllegalArgumentException.class);
    verifyNoInteractions(resetPasswordUseCase);
  }
}
