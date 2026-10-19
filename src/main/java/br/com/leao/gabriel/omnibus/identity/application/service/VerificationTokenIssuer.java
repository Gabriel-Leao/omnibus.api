package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.domain.exception.DailyTokenLimitExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.ActivationTokenGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpIssuanceRateLimiterPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import jakarta.transaction.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Centralises verification token issuance.
 *
 * <p>Responsible for enforcing issuance limits, revoking previous active tokens, generating and
 * hashing credentials, persisting tokens, and returning plain-text credentials to the caller.
 */
@Component
@Transactional
@RequiredArgsConstructor
public class VerificationTokenIssuer {

  private static final int MAX_TOKENS_PER_DAY = 3;
  private static final long DEFAULT_EXPIRATION_MINUTES = 15;
  private static final long STAFF_ACTIVATION_EXPIRATION_MINUTES = 48 * 60;

  private final OtpGeneratorPort otpGenerator;
  private final ActivationTokenGeneratorPort activationTokenGenerator;
  private final UserTokenRepositoryPort userTokenRepository;
  private final OtpIssuanceRateLimiterPort rateLimiter;

  /**
   * Issues a verification OTP using the default expiration time.
   *
   * @param userId the identifier of the user receiving the OTP
   * @param type   the type of OTP being issued
   * @return the plain-text OTP
   */
  public String issue(String userId, TokenType type) {
    return issue(userId, type, DEFAULT_EXPIRATION_MINUTES);
  }

  /**
   * Issues a verification OTP using a custom expiration time.
   *
   * @param userId            the identifier of the user receiving the OTP
   * @param type              the type of OTP being issued
   * @param expirationMinutes the OTP expiration time in minutes
   * @return the plain-text OTP
   */
  public String issue(String userId, TokenType type, long expirationMinutes) {
    return issueInternal(
        userId, type, null, expirationMinutes, otpGenerator::generateCode, otpGenerator::hash);
  }

  /**
   * Issues a random activation token for a newly created staff account.
   *
   * @param userId the identifier of the staff account
   * @return the plain-text activation token
   */
  public String issueStaffActivationToken(String userId) {
    return issueInternal(
        userId,
        TokenType.ACCOUNT_ACTIVATION,
        null,
        STAFF_ACTIVATION_EXPIRATION_MINUTES,
        activationTokenGenerator::generateToken,
        activationTokenGenerator::hash);
  }

  /**
   * Issues a verification OTP for changing a user's email address.
   *
   * @param userId      the identifier of the user requesting the email change
   * @param targetEmail the new email address
   * @return the plain-text OTP
   */
  public String issueForEmailChange(String userId, String targetEmail) {
    return issueInternal(
        userId,
        TokenType.EMAIL_CHANGE,
        targetEmail,
        DEFAULT_EXPIRATION_MINUTES,
        otpGenerator::generateCode,
        otpGenerator::hash);
  }

  private String issueInternal(
      String userId,
      TokenType type,
      String targetEmail,
      long expirationMinutes,
      Supplier<String> credentialGenerator,
      Function<String, String> credentialHasher) {

    long count = rateLimiter.incrementAndGet(userId, type);

    if (count > MAX_TOKENS_PER_DAY) {
      throw new DailyTokenLimitExceededException();
    }

    var activeToken = userTokenRepository.findActiveByUserId(userId);
    activeToken.ifPresent(token -> userTokenRepository.save(token.revoke()));
    userTokenRepository.flush();

    String credential = credentialGenerator.get();
    String credentialHash = credentialHasher.apply(credential);
    Instant expiresAt = Instant.now().plus(expirationMinutes, ChronoUnit.MINUTES);

    UserToken token =
        type == TokenType.EMAIL_CHANGE
            ? UserToken.issueForEmailChange(userId, credentialHash, targetEmail, expiresAt)
            : UserToken.issue(userId, credentialHash, type, expiresAt);

    userTokenRepository.save(token);

    return credential;
  }
}
