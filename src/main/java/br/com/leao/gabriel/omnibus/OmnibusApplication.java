package br.com.leao.gabriel.omnibus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

/**
 * Classe principal utilizada para inicializar a aplicação.
 */
@Modulithic(sharedModules = "kernel")
@SpringBootApplication
public class OmnibusApplication {

  /**
   * Inicia a aplicação Omnibus API.
   *
   * @param args argumentos de linha de comando passados para a aplicação
   */
  public static void main(String[] args) {
    SpringApplication.run(OmnibusApplication.class, args);
  }
}
