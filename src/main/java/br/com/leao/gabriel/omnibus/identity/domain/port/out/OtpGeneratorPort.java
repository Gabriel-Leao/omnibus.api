package br.com.leao.gabriel.omnibus.identity.domain.port.out;

/**
 * Port de saída para geração e hashing de códigos de verificação de uso único.
 */
public interface OtpGeneratorPort {

  /**
   * Gera um código numérico aleatório de 6 dígitos adequado para exibição ao usuário.
   */
  String generateCode();

  /**
   * Calcula um hash estável e unidirecional de um código para armazenamento seguro.
   */
  String hash(String code);
}
