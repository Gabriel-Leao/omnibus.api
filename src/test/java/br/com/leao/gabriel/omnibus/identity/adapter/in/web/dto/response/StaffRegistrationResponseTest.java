package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.response;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StaffRegistrationResponseTest {

  @Test
  @DisplayName("Should only say that a link was sent, never carrying the token itself")
  void shouldNotCarryTheToken() {
    // when
    StaffRegistrationResponse response = StaffRegistrationResponse.standard();

    // then
    assertThat(response.message()).isEqualTo("It was send a link to your e-mail");
    assertThat(response.message()).doesNotContain("token", "http");
  }
}
