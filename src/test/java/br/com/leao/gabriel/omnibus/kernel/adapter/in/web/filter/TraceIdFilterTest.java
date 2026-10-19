package br.com.leao.gabriel.omnibus.kernel.adapter.in.web.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.ServletException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class TraceIdFilterTest {

  private final TraceIdFilter filter = new TraceIdFilter();

  @AfterEach
  void clearMdc() {
    MDC.clear();
  }

  @Test
  @DisplayName("Should expose a UUID trace id in the response header")
  void shouldSetTraceIdHeader() throws Exception {
    // given
    MockHttpServletResponse response = new MockHttpServletResponse();

    // when
    filter.doFilter(new MockHttpServletRequest(), response, (req, res) -> {});

    // then
    String traceId = response.getHeader(TraceIdFilter.TRACE_ID_HEADER);
    assertThat(traceId).isNotNull();
    assertThat(UUID.fromString(traceId)).isNotNull();
  }

  @Test
  @DisplayName("Should make the same trace id available to the logs while the request runs")
  void shouldPutTraceIdInMdcDuringTheRequest() throws Exception {
    // given
    MockHttpServletResponse response = new MockHttpServletResponse();
    List<String> seenInChain = new ArrayList<>();

    // when
    filter.doFilter(
        new MockHttpServletRequest(),
        response,
        (req, res) -> seenInChain.add(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY)));

    // then
    assertThat(seenInChain).containsExactly(response.getHeader(TraceIdFilter.TRACE_ID_HEADER));
  }

  @Test
  @DisplayName("Should clear the trace id afterwards so it does not leak into the next request")
  void shouldClearMdcAfterTheRequest() throws Exception {
    // when
    filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (req, res) -> {});

    // then
    assertThat(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY)).isNull();
  }

  @Test
  @DisplayName("Should clear the trace id even when the request fails")
  void shouldClearMdcWhenTheRequestFails() {
    // when / then
    assertThatThrownBy(
            () ->
                filter.doFilter(
                    new MockHttpServletRequest(),
                    new MockHttpServletResponse(),
                    (req, res) -> {
                      throw new ServletException("boom");
                    }))
        .isInstanceOf(ServletException.class);
    assertThat(MDC.get(TraceIdFilter.TRACE_ID_MDC_KEY)).isNull();
  }

  @Test
  @DisplayName("Should give every request its own trace id")
  void shouldGenerateDifferentTraceIdPerRequest() throws Exception {
    // given
    MockHttpServletResponse first = new MockHttpServletResponse();
    MockHttpServletResponse second = new MockHttpServletResponse();

    // when
    filter.doFilter(new MockHttpServletRequest(), first, (req, res) -> {});
    filter.doFilter(new MockHttpServletRequest(), second, (req, res) -> {});

    // then
    assertThat(first.getHeader(TraceIdFilter.TRACE_ID_HEADER))
        .isNotEqualTo(second.getHeader(TraceIdFilter.TRACE_ID_HEADER));
  }
}
