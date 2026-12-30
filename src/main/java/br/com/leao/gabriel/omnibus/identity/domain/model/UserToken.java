package br.com.leao.gabriel.omnibus.identity.domain.model;

import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidVerificationCodeException;
import java.time.Instant;
import java.util.Objects;
import lombok.Getter;

/**
 * Código de verificação de uso único e validade limitada, identificado apenas pelo hash do seu
 * valor em texto claro.
 *
 * <p>Tokens podem ser usados para ativação de conta, redefinição de senha, alteração de e-mail ou
 * outras finalidades de verificação.
 */
@Getter
public class UserToken {

  /**
   * Número máximo de tentativas de verificação permitidas para o token.
   */
  public static final int MAX_ATTEMPTS = 3;

  /**
   * Tempo mínimo que deve decorrer antes de solicitar um novo código para a mesma finalidade.
   */
  public static final long RESEND_COOLDOWN_SECONDS = 60;

  private final Long id;
  private final String userId;
  private final String codeHash;
  private final TokenType type;
  private final String targetEmail;
  private final int attempts;
  private final TokenStatus tokenStatus;
  private final Instant expiresAt;
  private final Instant createdAt;
  private final Instant usedAt;
  private final Instant revokedAt;

  private UserToken(
      Long id,
      String userId,
      String codeHash,
      TokenType type,
      String targetEmail,
      int attempts,
      TokenStatus tokenStatus,
      Instant expiresAt,
      Instant createdAt,
      Instant usedAt,
      Instant revokedAt) {

    this.id = id;
    this.userId = Objects.requireNonNull(userId, "User id must not be null");
    this.codeHash = Objects.requireNonNull(codeHash, "Code hash must not be null");
    this.type = Objects.requireNonNull(type, "Type must not be null");
    this.targetEmail = targetEmail;
    this.attempts = attempts;
    this.tokenStatus = Objects.requireNonNull(tokenStatus, "Status must not be null");
    this.expiresAt = Objects.requireNonNull(expiresAt, "Expiration must not be null");
    this.createdAt = createdAt;
    this.usedAt = usedAt;
    this.revokedAt = revokedAt;
  }

  /**
   * Emite um novo token para ativação ou redefinição de senha.
   */
  public static UserToken issue(String userId, String codeHash, TokenType type, Instant expiresAt) {

    if (type == TokenType.EMAIL_CHANGE) {
      throw new IllegalArgumentException("Use issueForEmailChange(...) for EMAIL_CHANGE tokens");
    }

    return new UserToken(
        null,
        userId,
        codeHash,
        type,
        null,
        0,
        TokenStatus.ACTIVE,
        expiresAt,
        Instant.now(),
        null,
        null);
  }

  /**
   * Emite um novo token especificamente para confirmar um novo endereço de e-mail.
   */
  public static UserToken issueForEmailChange(
      String userId, String codeHash, String targetEmail, Instant expiresAt) {

    Objects.requireNonNull(targetEmail, "Target email must not be null for EMAIL_CHANGE tokens");

    return new UserToken(
        null,
        userId,
        codeHash,
        TokenType.EMAIL_CHANGE,
        targetEmail,
        0,
        TokenStatus.ACTIVE,
        expiresAt,
        Instant.now(),
        null,
        null);
  }

  /**
   * Reconstrói um token a partir do seu estado persistido.
   */
  public static UserToken reconstruct(
      Long id,
      String userId,
      String codeHash,
      TokenType type,
      String targetEmail,
      int attempts,
      TokenStatus status,
      Instant expiresAt,
      Instant createdAt,
      Instant usedAt,
      Instant revokedAt) {

    Objects.requireNonNull(id, "Id must not be null when reconstructing a persisted token");

    Objects.requireNonNull(createdAt, "CreatedAt must not be null when reconstructing");

    return new UserToken(
        id,
        userId,
        codeHash,
        type,
        targetEmail,
        attempts,
        status,
        expiresAt,
        createdAt,
        usedAt,
        revokedAt);
  }

  /**
   * Retorna uma cópia deste token com uma tentativa adicional de verificação.
   *
   * <p>Ao atingir o número máximo de tentativas, o token é revogado imediatamente.
   */
  public UserToken registerFailedAttempt() {
    if (!isUsable()) {
      throw new InvalidVerificationCodeException();
    }

    int newAttempts = attempts + 1;

    boolean exhausted = newAttempts >= MAX_ATTEMPTS;
    TokenStatus newStatus = exhausted ? TokenStatus.REVOKED : TokenStatus.ACTIVE;
    Instant newRevokedAt = exhausted ? Instant.now() : revokedAt;

    return new UserToken(
        id,
        userId,
        codeHash,
        type,
        targetEmail,
        newAttempts,
        newStatus,
        expiresAt,
        createdAt,
        usedAt,
        newRevokedAt);
  }

  /**
   * Marca este token como utilizado após uma verificação bem-sucedida.
   */
  public UserToken markUsed() {
    if (!isUsable()) {
      throw new InvalidVerificationCodeException();
    }

    return new UserToken(
        id,
        userId,
        codeHash,
        type,
        targetEmail,
        attempts + 1,
        TokenStatus.USED,
        expiresAt,
        createdAt,
        Instant.now(),
        revokedAt);
  }

  /**
   * Retorna se este token foi revogado.
   *
   * @return {@code true} quando o token estiver revogado
   */
  public boolean isRevoked() {
    return tokenStatus == TokenStatus.REVOKED;
  }

  /**
   * Retorna uma cópia deste token marcada como revogada.
   *
   * @return o token revogado
   */
  public UserToken revoke() {
    if (isRevoked()) {
      return this;
    }

    return new UserToken(
        id,
        userId,
        codeHash,
        type,
        targetEmail,
        attempts,
        TokenStatus.REVOKED,
        expiresAt,
        createdAt,
        usedAt,
        Instant.now());
  }

  /**
   * Marca este token como expirado quando seu prazo de validade já tiver passado.
   */
  public UserToken expire() {
    if (tokenStatus != TokenStatus.ACTIVE || !isExpiredByTime()) {
      return this;
    }

    return new UserToken(
        id,
        userId,
        codeHash,
        type,
        targetEmail,
        attempts,
        TokenStatus.EXPIRED,
        expiresAt,
        createdAt,
        usedAt,
        revokedAt);
  }

  /**
   * Retorna se o prazo de validade já expirou.
   *
   * <p>Essa verificação independe do status persistido, garantindo que um token expirado não possa
   * ser usado mesmo se a rotina de expiração ainda não tiver sido executada.
   */
  public boolean isExpired() {
    return isExpiredByTime() || tokenStatus == TokenStatus.EXPIRED;
  }

  private boolean isExpiredByTime() {
    return !Instant.now().isBefore(expiresAt);
  }

  /**
   * Retorna se este token já foi utilizado.
   *
   * @return {@code true} quando o token tiver sido utilizado
   */
  public boolean isUsed() {
    return tokenStatus == TokenStatus.USED;
  }

  /**
   * Retorna se o número máximo de tentativas de verificação foi atingido.
   *
   * @return {@code true} quando o limite de tentativas tiver sido atingido
   */
  public boolean isAttemptsExceeded() {
    return attempts >= MAX_ATTEMPTS;
  }

  /**
   * Indica se este token pode ser usado atualmente para verificação.
   */
  public boolean isUsable() {
    return tokenStatus == TokenStatus.ACTIVE && !isExpiredByTime() && !isAttemptsExceeded();
  }

  /**
   * Indica se já passou tempo suficiente desde a emissão para permitir solicitar um novo código.
   */
  public boolean isResendAllowed() {
    return !Instant.now().isBefore(createdAt.plusSeconds(RESEND_COOLDOWN_SECONDS));
  }
}
