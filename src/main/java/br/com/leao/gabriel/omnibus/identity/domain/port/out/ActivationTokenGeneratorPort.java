package br.com.leao.gabriel.omnibus.identity.domain.port.out;

/**
 * Output port for generating and hashing high-entropy activation tokens.
 *
 * <p>This is the counterpart of {@link OtpGeneratorPort} for credentials that are delivered as
 * links rather than typed in by hand. They are long enough to be unguessable, so brute-force
 * guessing is not a practical concern. As with one-time codes, only the hash is ever stored.
 */
public interface ActivationTokenGeneratorPort {

  /**
   * Generates a random, URL-safe token suitable for embedding in a link.
   *
   * @return the plain-text token, which must be delivered to the user and never stored
   */
  String generateToken();

  /**
   * Computes a stable, one-way hash of a token, for safe storage and lookup.
   *
   * <p>The same input always produces the same output, which is what allows a token received in a
   * link to be matched against the stored hash.
   *
   * @param token the plain-text token to hash
   * @return the hash of the token
   */
  String hash(String token);
}
