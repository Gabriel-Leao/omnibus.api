package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.jspecify.annotations.NonNull;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Adiciona um identificador único de rastreamento a cada requisição HTTP.
 */
@Component
public class TraceIdFilter extends OncePerRequestFilter {

  /**
   * Chave MDC usada para armazenar o identificador de rastreamento da requisição.
   */
  public static final String TRACE_ID_MDC_KEY = "traceId";

  /**
   * Cabeçalho HTTP usado para expor o identificador de rastreamento da requisição.
   */
  public static final String TRACE_ID_HEADER = "X-Trace-Id";

  /**
   * Processa uma requisição HTTP adicionando e limpando seu identificador de rastreamento.
   */
  @Override
  protected void doFilterInternal(
      @NonNull HttpServletRequest request,
      @NonNull HttpServletResponse response,
      @NonNull FilterChain filterChain)
      throws ServletException, IOException {

    String traceId = UUID.randomUUID().toString();

    try {
      MDC.put(TRACE_ID_MDC_KEY, traceId);
      response.setHeader(TRACE_ID_HEADER, traceId);

      filterChain.doFilter(request, response);
    } finally {
      MDC.remove(TRACE_ID_MDC_KEY);
    }
  }
}
