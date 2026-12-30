package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpGeneratorPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/**
 * Gera códigos OTP numéricos de 6 dígitos e calcula seus hashes com SHA-256.
 */
@Component
public class Sha256OtpGeneratorAdapter implements OtpGeneratorPort {

  private static final int CODE_LENGTH = 6;
  private final SecureRandom random = new SecureRandom();

  /**
   * Gera um OTP numérico criptograficamente seguro de seis dígitos.
   *
   * @return o OTP gerado
   */
  @Override
  public String generateCode() {
    int bound = (int) Math.pow(10, CODE_LENGTH);
    int code = random.nextInt(bound);
    return String.format("%0" + CODE_LENGTH + "d", code);
  }

  /**
   * Calcula o hash SHA-256 de um OTP.
   *
   * @param code OTP a ser convertido em hash
   * @return o hash SHA-256 em hexadecimal
   */
  @Override
  public String hash(String code) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hashBytes = digest.digest(code.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hashBytes);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 algorithm not available", e);
    }
  }
}
