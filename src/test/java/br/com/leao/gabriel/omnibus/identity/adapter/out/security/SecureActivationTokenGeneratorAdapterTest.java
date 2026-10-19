package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SecureActivationTokenGeneratorAdapterTest {

  private static final String SHA256_OF_ABC =
      "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

  private final SecureActivationTokenGeneratorAdapter generator =
      new SecureActivationTokenGeneratorAdapter();

  @Test
  @DisplayName("Should generate a URL-safe token carrying 256 bits of randomness")
  void shouldGenerateUrlSafeToken() {
    for (int i = 0; i < 500; i++) {
      assertThat(generator.generateToken()).matches("[A-Za-z0-9_-]{43}");
    }
  }

  @Test
  @DisplayName("Should never generate the same token twice")
  void shouldGenerateUniqueTokens() {
    // when
    Set<String> tokens = new HashSet<>();
    for (int i = 0; i < 1000; i++) {
      tokens.add(generator.generateToken());
    }

    // then
    assertThat(tokens).hasSize(1000);
  }

  @Test
  @DisplayName("Should hash a token with SHA-256 in lowercase hexadecimal")
  void shouldHashWithSha256() {
    // then
    assertThat(generator.hash("abc")).isEqualTo(SHA256_OF_ABC);
  }

  @Test
  @DisplayName("Should hash a token deterministically so the link can be matched to its hash")
  void shouldHashDeterministically() {
    // given
    String token = generator.generateToken();

    // then
    assertThat(generator.hash(token)).isEqualTo(generator.hash(token));
    assertThat(generator.hash(token)).isNotEqualTo(token);
  }

  @Test
  @DisplayName("Should fit the hash in the 64 character database column")
  void shouldProduceHashThatFitsTheColumn() {
    // then
    assertThat(generator.hash(generator.generateToken())).hasSize(64);
  }
}
