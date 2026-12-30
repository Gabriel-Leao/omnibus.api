package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.domain.exception.DailyTokenLimitExceededException;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.ActivationTokenGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpIssuanceRateLimiterPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Centraliza a emissão de tokens de verificação.
 *
 * <p>Responsável por aplicar limites de emissão, revogar tokens ativos anteriores, gerar e fazer o
 * hash das credenciais, persistir os tokens e retornar as credenciais em texto claro ao chamador.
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
   * Emite um OTP de verificação usando o tempo de expiração padrão.
   *
   * @param userId identificador do usuário que receberá o OTP
   * @param type   tipo de OTP a ser emitido
   * @return o OTP em texto claro
   */
  public String issue(String userId, TokenType type) {
    return issue(userId, type, DEFAULT_EXPIRATION_MINUTES);
  }

  /**
   * Emite um OTP de verificação usando um tempo de expiração personalizado.
   *
   * @param userId            identificador do usuário que receberá o OTP
   * @param type              tipo de OTP a ser emitido
   * @param expirationMinutes tempo de expiração do OTP em minutos
   * @return o OTP em texto claro
   */
  public String issue(String userId, TokenType type, long expirationMinutes) {
    return issueInternal(
            userId,
            type,
            null,
            expirationMinutes,
            otpGenerator::generateCode,
            otpGenerator::hash,
            true)
        .orElseThrow(DailyTokenLimitExceededException::new);
  }

  /**
   * Tenta emitir um OTP de verificação com o tempo de expiração padrão sem lançar exceção quando o
   * limite diário é atingido.
   *
   * <p>Usado por endpoints públicos que devem preservar respostas idênticas para anti-enumeração.
   * Retornar {@link Optional#empty()} evita marcar a transação corrente como rollback-only.
   *
   * @param userId identificador do usuário que receberá o OTP
   * @param type   tipo de OTP a ser emitido
   * @return o OTP em texto claro, ou {@link Optional#empty()} se o limite diário foi excedido
   */
  public Optional<String> tryIssue(String userId, TokenType type) {
    return issueInternal(
        userId,
        type,
        null,
        DEFAULT_EXPIRATION_MINUTES,
        otpGenerator::generateCode,
        otpGenerator::hash,
        false);
  }

  /**
   * Emite um token aleatório de ativação para uma conta de colaborador recém-criada.
   *
   * @param userId identificador da conta do colaborador
   * @return o token de ativação em texto claro
   */
  public String issueStaffActivationToken(String userId) {
    return issueInternal(
            userId,
            TokenType.ACCOUNT_ACTIVATION,
            null,
            STAFF_ACTIVATION_EXPIRATION_MINUTES,
            activationTokenGenerator::generateToken,
            activationTokenGenerator::hash,
            true)
        .orElseThrow(DailyTokenLimitExceededException::new);
  }

  /**
   * Emite um OTP de verificação para alteração do endereço de e-mail do usuário.
   *
   * @param userId      identificador do usuário que solicitou a alteração
   * @param targetEmail novo endereço de e-mail
   * @return o OTP em texto claro
   */
  public String issueForEmailChange(String userId, String targetEmail) {
    return issueInternal(
            userId,
            TokenType.EMAIL_CHANGE,
            targetEmail,
            DEFAULT_EXPIRATION_MINUTES,
            otpGenerator::generateCode,
            otpGenerator::hash,
            true)
        .orElseThrow(DailyTokenLimitExceededException::new);
  }

  private Optional<String> issueInternal(
      String userId,
      TokenType type,
      String targetEmail,
      long expirationMinutes,
      Supplier<String> credentialGenerator,
      Function<String, String> credentialHasher,
      boolean throwOnDailyLimit) {

    long count = rateLimiter.incrementAndGet(userId, type);

    if (count > MAX_TOKENS_PER_DAY) {
      if (throwOnDailyLimit) {
        throw new DailyTokenLimitExceededException();
      }
      return Optional.empty();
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

    return Optional.of(credential);
  }
}
