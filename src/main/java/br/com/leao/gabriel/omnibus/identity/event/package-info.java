/**
 * Eventos publicados pelo módulo {@code identity}, expostos a outros módulos como a interface
 * nomeada {@code events}.
 *
 * <p>Os eventos são records simples compostos por valores básicos. Cada um carrega tudo o que seus
 * listeners precisam, para que nenhum listener tenha que consultar novamente {@code identity} ou
 * depender do seu modelo de domínio.
 */
@org.springframework.modulith.NamedInterface("events")
package br.com.leao.gabriel.omnibus.identity.event;
