package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class Sha256OtpGeneratorAdapterTest {

  private static final String SHA256_OF_123456 =
      "8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92";

  private final Sha256OtpGeneratorAdapter generator = new Sha256OtpGeneratorAdapter();

  @Test
  @DisplayName("Should always generate a code made of exactly six digits")
  void shouldGenerateSixDigitCodes() {
    for (int i = 0; i < 2000; i++) {
      assertThat(generator.generateCode()).matches("\\d{6}");
    }
  }

  @Test
  @DisplayName("Should keep leading zeros so that every code has the same length")
  void shouldKeepLeadingZeros() {
    // when
    boolean sawLeadingZero = false;
    for (int i = 0; i < 5000 && !sawLeadingZero; i++) {
      sawLeadingZero = generator.generateCode().startsWith("0");
    }

    // then
    assertThat(sawLeadingZero).isTrue();
  }

  @Test
  @DisplayName("Should not repeat the same code")
  void shouldGenerateDifferentCodes() {
    // when
    Set<String> codes = new HashSet<>();
    for (int i = 0; i < 200; i++) {
      codes.add(generator.generateCode());
    }

    // then
    assertThat(codes.size()).isGreaterThan(100);
  }

  @Test
  @DisplayName("Should hash a code with SHA-256 in lowercase hexadecimal")
  void shouldHashWithSha256() {
    // then
    assertThat(generator.hash("123456")).isEqualTo(SHA256_OF_123456);
  }

  @Test
  @DisplayName("Should produce the same hash for the same code, so a submitted code can be matched")
  void shouldHashDeterministically() {
    // then
    assertThat(generator.hash("482913")).isEqualTo(generator.hash("482913"));
  }

  @Test
  @DisplayName("Should produce different hashes for different codes")
  void shouldHashDifferentCodesDifferently() {
    // then
    assertThat(generator.hash("482913")).isNotEqualTo(generator.hash("482914"));
  }

  @Test
  @DisplayName("Should never expose the plain code in its hash")
  void shouldNotLeakThePlainCode() {
    // when
    String hash = generator.hash("482913");

    // then
    assertThat(hash).hasSize(64).doesNotContain("482913");
  }
}
