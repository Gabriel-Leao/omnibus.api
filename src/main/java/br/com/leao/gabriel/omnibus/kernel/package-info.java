/**
 * Kernel compartilhado: infraestrutura da qual todos os módulos dependem.
 *
 * <p>Reúne a configuração de segurança, parsing de JWT e filtro de autenticação, rastreamento de
 * requisições, tratamento global de exceções, constraints de validação e as exceções base de
 * domínio. É declarado como módulo aberto, permitindo que outros módulos dependam diretamente de
 * qualquer um dos seus tipos.
 */
@ApplicationModule(type = Type.OPEN)
package br.com.leao.gabriel.omnibus.kernel;

import org.springframework.modulith.ApplicationModule;
import org.springframework.modulith.ApplicationModule.Type;
