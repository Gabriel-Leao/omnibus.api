package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import br.com.leao.gabriel.omnibus.identity.domain.port.out.ActivationTokenGeneratorPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/**
 * Generates cryptographically secure activation tokens and hashes them using SHA-256.
 */
@Component
public class SecureActivationTokenGeneratorAdapter implements ActivationTokenGeneratorPort {

  private static final int TOKEN_LENGTH_BYTES = 32;

  private final SecureRandom random = new SecureRandom();

  /**
   * Generates a cryptographically secure activation token.
   *
   * @return the URL-safe Base64-encoded token
   */
  @Override
  public String generateToken() {
    byte[] tokenBytes = new byte[TOKEN_LENGTH_BYTES];
    random.nextBytes(tokenBytes);

    return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
  }

  /**
   * Hashes an activation token using SHA-256.
   *
   * @param token the token to hash
   * @return the hexadecimal SHA-256 hash
   */
  @Override
  public String hash(String token) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hashBytes = digest.digest(token.getBytes(StandardCharsets.UTF_8));

      return HexFormat.of().formatHex(hashBytes);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 algorithm not available", e);
    }
  }
}
