package br.com.leao.gabriel.omnibus.identity.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class RedisOtpIssuanceRateLimiterAdapterTest {

  private static final String USER_ID = "user-id";

  @Mock private StringRedisTemplate redisTemplate;
  @Mock private ValueOperations<String, String> valueOperations;

  private RedisOtpIssuanceRateLimiterAdapter adapter;

  @BeforeEach
  void setUp() {
    adapter = new RedisOtpIssuanceRateLimiterAdapter(redisTemplate);
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
  }

  @Test
  @DisplayName("Should start the 24 hour window when the first code is issued")
  void shouldStartWindowOnFirstIssuance() {
    // given
    when(valueOperations.increment("otp-rate-limit:user-id:ACCOUNT_ACTIVATION")).thenReturn(1L);

    // when
    long count = adapter.incrementAndGet(USER_ID, TokenType.ACCOUNT_ACTIVATION);

    // then
    assertThat(count).isEqualTo(1);
    verify(redisTemplate).expire("otp-rate-limit:user-id:ACCOUNT_ACTIVATION", Duration.ofHours(24));
  }

  @Test
  @DisplayName("Should not extend the window on later issuances")
  void shouldNotExtendWindowOnLaterIssuances() {
    // given
    when(valueOperations.increment("otp-rate-limit:user-id:PASSWORD_RESET")).thenReturn(2L);

    // when
    long count = adapter.incrementAndGet(USER_ID, TokenType.PASSWORD_RESET);

    // then
    assertThat(count).isEqualTo(2);
    verify(redisTemplate, never()).expire(any(), any(Duration.class));
  }

  @Test
  @DisplayName("Should count each purpose separately for the same user")
  void shouldCountEachPurposeSeparately() {
    // given
    when(valueOperations.increment("otp-rate-limit:user-id:ACCOUNT_ACTIVATION")).thenReturn(3L);
    when(valueOperations.increment("otp-rate-limit:user-id:PASSWORD_RESET")).thenReturn(1L);

    // then
    assertThat(adapter.incrementAndGet(USER_ID, TokenType.ACCOUNT_ACTIVATION)).isEqualTo(3);
    assertThat(adapter.incrementAndGet(USER_ID, TokenType.PASSWORD_RESET)).isEqualTo(1);
  }

  @Test
  @DisplayName("Should count each user separately")
  void shouldCountEachUserSeparately() {
    // given
    when(valueOperations.increment("otp-rate-limit:user-a:PASSWORD_RESET")).thenReturn(3L);
    when(valueOperations.increment("otp-rate-limit:user-b:PASSWORD_RESET")).thenReturn(1L);

    // then
    assertThat(adapter.incrementAndGet("user-a", TokenType.PASSWORD_RESET)).isEqualTo(3);
    assertThat(adapter.incrementAndGet("user-b", TokenType.PASSWORD_RESET)).isEqualTo(1);
  }

  @Test
  @DisplayName("Should report zero when Redis returns no counter")
  void shouldReportZeroWhenRedisReturnsNothing() {
    // given
    when(valueOperations.increment("otp-rate-limit:user-id:PASSWORD_RESET")).thenReturn(null);

    // then
    assertThat(adapter.incrementAndGet(USER_ID, TokenType.PASSWORD_RESET)).isZero();
  }
}
