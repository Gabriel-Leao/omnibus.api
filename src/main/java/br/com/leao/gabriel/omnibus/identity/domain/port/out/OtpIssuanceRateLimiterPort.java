package br.com.leao.gabriel.omnibus.identity.domain.port.out;

import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;

/**
 * Port de saída para acompanhar quantos códigos de verificação foram emitidos para um usuário em
 * uma janela móvel de 24 horas, independentemente de como a contagem é armazenada.
 */
public interface OtpIssuanceRateLimiterPort {

  /**
   * Incrementa o contador de emissão para o par usuário/tipo informado e retorna o novo total.
   *
   * @param userId conta que está solicitando um novo código
   * @param type   tipo de token sendo emitido
   * @return a contagem após este incremento
   */
  long incrementAndGet(String userId, TokenType type);
}
