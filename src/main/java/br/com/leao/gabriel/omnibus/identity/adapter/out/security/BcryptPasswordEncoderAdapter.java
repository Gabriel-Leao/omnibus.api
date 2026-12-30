package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Adapta a codificação de senhas BCrypt ao port de codificação de senhas da aplicação.
 */
@Component
public class BcryptPasswordEncoderAdapter implements PasswordEncoderPort {

  private final BCryptPasswordEncoder delegate = new BCryptPasswordEncoder();

  /**
   * Codifica uma senha em texto claro usando BCrypt.
   */
  @Override
  public String encode(String rawPassword) {
    return delegate.encode(rawPassword);
  }

  /**
   * Verifica se uma senha em texto claro corresponde a uma senha codificada.
   */
  @Override
  public boolean matches(String rawPassword, String encodedPassword) {
    return delegate.matches(rawPassword, encodedPassword);
  }
}
