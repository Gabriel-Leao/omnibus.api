package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import br.com.leao.gabriel.omnibus.identity.domain.exception.CustomerNotFoundException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.DailyTokenLimitExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedEmployeeCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidActivationTokenException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidCredentialsException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.ResendCooldownActiveException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.VerificationAttemptsExceededException;
import br.com.leao.gabriel.omnibus.kernel.adapter.in.web.filter.TraceIdFilter;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.ExceptionHandlerMethodResolver;

class GlobalExceptionHandlerTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
  private final ExceptionHandlerMethodResolver resolver =
      new ExceptionHandlerMethodResolver(GlobalExceptionHandler.class);

  @AfterEach
  void clearMdc() {
    MDC.clear();
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @DisplayName("Should translate each domain exception into the HTTP status of its category")
  @MethodSource("domainExceptions")
  void shouldTranslateDomainExceptions(Exception exception, HttpStatus expected) throws Exception {
    // when
    ResponseEntity<ErrorResponseDto> response = handle(exception);

    // then
    assertThat(response.getStatusCode()).isEqualTo(expected);
    assertThat(response.getBody().status()).isEqualTo(expected.value());
    assertThat(response.getBody().message()).isEqualTo(exception.getMessage());
    assertThat(response.getBody().timestamp()).isNotNull();
  }

  @Test
  @DisplayName("Should treat an invalid activation token as a client error, never as a 500")
  void shouldTreatInvalidActivationTokenAsClientError() throws Exception {
    // when
    ResponseEntity<ErrorResponseDto> response = handle(new InvalidActivationTokenException());

    // then
    assertThat(response.getStatusCode().is4xxClientError()).isTrue();
    assertThat(response.getBody().message()).isEqualTo("Invalid or expired activation token");
  }

  @Test
  @DisplayName("Should answer 400 with every failed field when the request body is invalid")
  void shouldListFieldErrorsOnValidationFailure() throws Exception {
    // given
    BindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
    bindingResult.addError(new FieldError("request", "email", "Invalid e-mail"));
    bindingResult.addError(new FieldError("request", "name", "Name can't be empty"));
    Method method = GlobalExceptionHandlerTest.class.getDeclaredMethod("endpoint", String.class);
    var exception =
        new MethodArgumentNotValidException(new MethodParameter(method, 0), bindingResult);

    // when
    ResponseEntity<ErrorResponseDto> response = handle(exception);

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().message()).isEqualTo("Validation failed");
    assertThat(response.getBody().fieldErrors())
        .containsExactlyInAnyOrder(
            new ErrorResponseDto.FieldErrorDto("email", "Invalid e-mail"),
            new ErrorResponseDto.FieldErrorDto("name", "Name can't be empty"));
  }

  @Test
  @DisplayName("Should answer 400 without echoing the content of a malformed body")
  void shouldAnswerBadRequestForMalformedBody() throws Exception {
    // given
    var exception =
        new HttpMessageNotReadableException(
            "JSON parse error: secret-detail", mock(HttpInputMessage.class));

    // when
    ResponseEntity<ErrorResponseDto> response = handle(exception);

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().message()).isEqualTo("Malformed request body");
  }

  @Test
  @DisplayName("Should hide the details of an unexpected failure")
  void shouldHideUnexpectedFailureDetails() throws Exception {
    // when
    ResponseEntity<ErrorResponseDto> response = handle(new RuntimeException("sensitive detail"));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    assertThat(response.getBody().message()).isEqualTo("An unexpected error occurred");
  }

  @Test
  @DisplayName("Should hide the database message when a constraint is violated")
  void shouldHideDatabaseMessage() throws Exception {
    // when
    ResponseEntity<ErrorResponseDto> response =
        handle(new DataIntegrityViolationException("duplicate key value violates users_email_key"));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody().message()).doesNotContain("users_email_key");
  }

  @Test
  @DisplayName("Should return the illegal argument message with status 400")
  void shouldAnswerBadRequestForIllegalArgument() throws Exception {
    // when
    ResponseEntity<ErrorResponseDto> response =
        handle(new IllegalArgumentException("Invalid input"));

    // then
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().message()).isEqualTo("Invalid input");
  }

  @Test
  @DisplayName("Should return the trace id of the request so a failure can be traced in the logs")
  void shouldIncludeTraceId() throws Exception {
    // given
    MDC.put(TraceIdFilter.TRACE_ID_MDC_KEY, "trace-123");

    // when
    ResponseEntity<ErrorResponseDto> response = handle(new RuntimeException("boom"));

    // then
    assertThat(response.getBody().traceId()).isEqualTo("trace-123");
  }

  static Stream<Arguments> domainExceptions() {
    return Stream.of(
        Arguments.of(new InvalidCredentialsException(), HttpStatus.FORBIDDEN),
        Arguments.of(new InvalidVerificationCodeException(), HttpStatus.FORBIDDEN),
        Arguments.of(new VerificationAttemptsExceededException(), HttpStatus.FORBIDDEN),
        Arguments.of(new InvalidStaffEmailException(), HttpStatus.FORBIDDEN),
        Arguments.of(new DailyTokenLimitExceededException(), HttpStatus.CONFLICT),
        Arguments.of(new ResendCooldownActiveException(), HttpStatus.CONFLICT),
        Arguments.of(new DuplicatedStaffEmailException(), HttpStatus.CONFLICT),
        Arguments.of(new DuplicatedEmployeeCodeException(), HttpStatus.CONFLICT),
        Arguments.of(new CustomerNotFoundException(UUID.randomUUID()), HttpStatus.NOT_FOUND));
  }

  @SuppressWarnings("unchecked")
  private ResponseEntity<ErrorResponseDto> handle(Exception exception) throws Exception {
    Method method = resolver.resolveMethodByThrowable(exception);
    assertThat(method).as("handler for " + exception.getClass().getSimpleName()).isNotNull();
    Object[] arguments =
        Arrays.stream(method.getParameterTypes())
            .map(type -> type.isInstance(exception) ? exception : new MockHttpServletRequest())
            .toArray();
    return (ResponseEntity<ErrorResponseDto>) method.invoke(handler, arguments);
  }

  @SuppressWarnings("unused")
  private void endpoint(String ignored) {}
}
