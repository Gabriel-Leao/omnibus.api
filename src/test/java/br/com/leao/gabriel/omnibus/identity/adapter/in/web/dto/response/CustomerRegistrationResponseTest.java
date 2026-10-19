package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CustomerRegistrationResponseTest {

  @Test
  @DisplayName("Should use one fixed message that does not reveal whether the account exists")
  void shouldUseTheSameGenericMessageEveryTime() {
    // then
    assertThat(CustomerRegistrationResponse.standard())
        .isEqualTo(CustomerRegistrationResponse.standard());
    assertThat(CustomerRegistrationResponse.standard().message())
        .isEqualTo("If the provided email is valid, further instructions have been sent to it.");
  }
}
