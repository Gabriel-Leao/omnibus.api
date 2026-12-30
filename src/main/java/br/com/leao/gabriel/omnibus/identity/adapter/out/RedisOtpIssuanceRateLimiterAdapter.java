package br.com.leao.gabriel.omnibus.identity.adapter.out;

import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.OtpIssuanceRateLimiterPort;
import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Controla a contagem de emissões de tokens usando Redis, combinando {@code INCR} atômico e
 * expiração móvel para implementar um limite de taxa em janela de 24 horas sem rotina de limpeza.
 */
@Component
public class RedisOtpIssuanceRateLimiterAdapter implements OtpIssuanceRateLimiterPort {

  private static final Duration WINDOW = Duration.ofHours(24);

  private final StringRedisTemplate redisTemplate;

  /**
   * Cria o adaptador com o template Redis usado para armazenar os contadores de emissão.
   */
  public RedisOtpIssuanceRateLimiterAdapter(StringRedisTemplate redisTemplate) {
    this.redisTemplate = redisTemplate;
  }

  /**
   * Incrementa o contador de emissão de OTP para um usuário e tipo de token.
   *
   * @param userId conta que está solicitando o OTP
   * @param type   tipo do OTP sendo emitido
   * @return a contagem atualizada de emissões
   */
  @Override
  public long incrementAndGet(String userId, TokenType type) {
    String key = "otp-rate-limit:%s:%s".formatted(userId, type.name());
    Long count = redisTemplate.opsForValue().increment(key);
    if (count != null && count == 1L) {
      redisTemplate.expire(key, WINDOW);
    }
    return count == null ? 0 : count;
  }
}
