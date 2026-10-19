package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BcryptPasswordEncoderAdapterTest {

  private static final String PASSWORD = "Password@123";

  private final BcryptPasswordEncoderAdapter encoder = new BcryptPasswordEncoderAdapter();

  @Test
  @DisplayName("Should never store the raw password")
  void shouldNotReturnTheRawPassword() {
    // then
    assertThat(encoder.encode(PASSWORD)).isNotEqualTo(PASSWORD).doesNotContain(PASSWORD);
  }

  @Test
  @DisplayName("Should produce a BCrypt hash that fits the 72 character column")
  void shouldProduceBcryptHash() {
    // when
    String hash = encoder.encode(PASSWORD);

    // then
    assertThat(hash).matches("\\$2[aby]\\$\\d{2}\\$.{53}");
    assertThat(hash.length()).isLessThanOrEqualTo(72);
  }

  @Test
  @DisplayName("Should salt every hash so equal passwords never share a hash")
  void shouldSaltEveryHash() {
    // then
    assertThat(encoder.encode(PASSWORD)).isNotEqualTo(encoder.encode(PASSWORD));
  }

  @Test
  @DisplayName("Should match the original password")
  void shouldMatchOriginalPassword() {
    // then
    assertThat(encoder.matches(PASSWORD, encoder.encode(PASSWORD))).isTrue();
  }

  @Test
  @DisplayName("Should not match a different password")
  void shouldNotMatchDifferentPassword() {
    // then
    assertThat(encoder.matches("Password@124", encoder.encode(PASSWORD))).isFalse();
  }

  @Test
  @DisplayName(
      "Should not match anything against a missing hash, such as a staff awaiting activation")
  void shouldNotMatchAgainstMissingHash() {
    // then
    assertThat(encoder.matches(PASSWORD, null)).isFalse();
  }
}
