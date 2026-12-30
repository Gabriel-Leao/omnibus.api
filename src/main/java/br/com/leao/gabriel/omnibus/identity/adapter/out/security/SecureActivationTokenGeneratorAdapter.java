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
 * Gera tokens de ativação criptograficamente seguros e calcula seus hashes com SHA-256.
 */
@Component
public class SecureActivationTokenGeneratorAdapter implements ActivationTokenGeneratorPort {

  private static final int TOKEN_LENGTH_BYTES = 32;

  private final SecureRandom random = new SecureRandom();

  /**
   * Gera um token de ativação criptograficamente seguro.
   *
   * @return o token codificado em Base64 seguro para URLs
   */
  @Override
  public String generateToken() {
    byte[] tokenBytes = new byte[TOKEN_LENGTH_BYTES];
    random.nextBytes(tokenBytes);

    return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
  }

  /**
   * Calcula o hash SHA-256 de um token de ativação.
   *
   * @param token token a ser convertido em hash
   * @return o hash SHA-256 em hexadecimal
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
