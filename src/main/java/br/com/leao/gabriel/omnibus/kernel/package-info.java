/**
 * Shared kernel: infrastructure that every module relies on.
 *
 * <p>It holds the security configuration, JWT parsing and authentication filter, request tracing,
 * global exception handling, validation constraints and the base domain exceptions. It is declared
 * as an open module, so other modules may depend on any of its types.
 */
@ApplicationModule(type = Type.OPEN)
package br.com.leao.gabriel.omnibus.kernel;

import org.springframework.modulith.ApplicationModule;
import org.springframework.modulith.ApplicationModule.Type;
