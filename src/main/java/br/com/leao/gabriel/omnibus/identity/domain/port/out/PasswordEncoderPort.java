package br.com.leao.gabriel.omnibus.identity.domain.port.out;

/**
 * Port de saída para codificação e verificação de senhas.
 */
public interface PasswordEncoderPort {

  /**
   * Codifica uma senha em texto claro.
   */
  String encode(String rawPassword);

  /**
   * Verifica se uma senha em texto claro corresponde a uma senha codificada.
   */
  boolean matches(String rawPassword, String encodedPassword);
}
