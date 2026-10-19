/**
 * Events published by the identity module, exposed to other modules as the {@code events} named
 * interface.
 *
 * <p>Events are plain records made of simple values. Each one carries everything its listeners
 * need, so that no listener has to call back into identity or depend on its domain model.
 */
@org.springframework.modulith.NamedInterface("events")
package br.com.leao.gabriel.omnibus.identity.event;
