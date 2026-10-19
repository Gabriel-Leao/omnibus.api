/**
 * Identity module: accounts and everything needed to prove who is acting.
 *
 * <p>It covers customer and staff accounts, registration, activation, authentication, password
 * reset, and the verification tokens behind them. The module is organised hexagonally: {@code
 * domain} holds the model and the ports, {@code application} the use cases and services, and {@code
 * adapter} the web, persistence and security implementations.
 *
 * <p>Other modules interact with identity only through the events in {@code identity.event}, which
 * is exposed as a named interface.
 */
@org.springframework.modulith.ApplicationModule
package br.com.leao.gabriel.omnibus.identity;
