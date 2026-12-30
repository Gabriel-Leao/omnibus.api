package br.com.leao.gabriel.omnibus.kernel.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Habilita a execução assíncrona de métodos e fornece o pool de threads utilizado.
 *
 * <p>Existe principalmente para que o envio de e-mails (veja {@code EmailNotifier}) nunca rode na
 * thread da requisição HTTP. Diversos endpoints são projetados deliberadamente para retornar a
 * mesma resposta independentemente de o e-mail estar cadastrado, evitando vazar a existência de
 * contas (ex.: {@code POST /password-reset}, {@code POST /auth/resend-activation}). Se o envio
 * fosse síncrono, o caminho que realmente envia e-mail levaria mais tempo que o retorno antecipado,
 * permitindo inferir a existência da conta pelo tempo de resposta. Executar o envio de forma
 * assíncrona remove esse sinal de timing.
 */
@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {

  /**
   * Constrói o executor que processa métodos anotados com {@code @Async}.
   *
   * <p>Duas threads principais são mantidas ativas. Tarefas adicionais aguardam em uma fila de até
   * 100 itens e o pool só cresce até o máximo de dez threads quando a fila enche. Quando ambos
   * estão esgotados, a política padrão rejeita a tarefa com exceção. As threads usam o prefixo
   * {@code notification-} para facilitar identificação em logs e thread dumps.
   *
   * @return o executor inicializado
   */
  @Override
  public Executor getAsyncExecutor() {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(2);
    executor.setMaxPoolSize(10);
    executor.setQueueCapacity(100);
    executor.setThreadNamePrefix("notification-");
    executor.initialize();
    return executor;
  }
}
