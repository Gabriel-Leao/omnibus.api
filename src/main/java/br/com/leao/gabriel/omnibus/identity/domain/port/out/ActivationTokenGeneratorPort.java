package br.com.leao.gabriel.omnibus.identity.domain.port.out;

/**
 * Port de saída para geração e hashing de tokens de ativação de alta entropia.
 *
 * <p>É o equivalente de {@link OtpGeneratorPort} para credenciais entregues como links em vez de
 * digitadas manualmente. Elas são longas o suficiente para serem impossíveis de adivinhar, então
 * força bruta não é uma preocupação prática. Assim como nos códigos de uso único, apenas o hash é
 * armazenado.
 */
public interface ActivationTokenGeneratorPort {

  /**
   * Gera um token aleatório e seguro para URLs, adequado para uso em links.
   *
   * @return o token em texto claro, que deve ser entregue ao usuário e nunca armazenado
   */
  String generateToken();

  /**
   * Calcula um hash estável e unidirecional de um token para armazenamento e busca seguros.
   *
   * <p>A mesma entrada sempre produz a mesma saída, permitindo comparar um token recebido em um
   * link com o hash persistido.
   *
   * @param token o token em texto claro a ser convertido em hash
   * @return o hash do token
   */
  String hash(String token);
}
