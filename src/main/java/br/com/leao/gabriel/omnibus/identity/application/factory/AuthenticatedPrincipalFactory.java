package br.com.leao.gabriel.omnibus.identity.application.factory;

import br.com.leao.gabriel.omnibus.identity.domain.model.AuthenticatedPrincipal;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Constrói instâncias de {@link AuthenticatedPrincipal} a partir de contas de domínio,
 * centralizando o mapeamento de cada tipo de conta para suas authorities e evitando duplicação
 * entre os serviços que emitem tokens (login, ativação de conta, etc.).
 */
@Component
public class AuthenticatedPrincipalFactory {

  /**
   * Constrói o principal representando um {@link Customer} autenticado.
   *
   * @param customer a conta do cliente
   * @return o principal autenticado correspondente
   */
  public AuthenticatedPrincipal forCustomer(Customer customer) {
    return new AuthenticatedPrincipal(
        customer.getId(), customer.getEmail(), Set.of("ROLE_CUSTOMER"));
  }

  /**
   * Constrói o principal representando um colaborador ({@link Staff}) autenticado.
   *
   * @param staff a conta do colaborador
   * @return o principal autenticado correspondente
   */
  public AuthenticatedPrincipal forStaff(Staff staff) {
    String authority = "ROLE_" + staff.getRole().name();
    return new AuthenticatedPrincipal(staff.getId(), staff.getEmail(), Set.of(authority));
  }
}
