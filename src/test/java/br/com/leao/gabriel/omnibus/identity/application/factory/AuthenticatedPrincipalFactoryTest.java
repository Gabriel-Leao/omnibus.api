package br.com.leao.gabriel.omnibus.identity.application.factory;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.activeCustomer;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.activeStaff;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.leao.gabriel.omnibus.identity.domain.model.AuthenticatedPrincipal;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class AuthenticatedPrincipalFactoryTest {

  private final AuthenticatedPrincipalFactory factory = new AuthenticatedPrincipalFactory();

  @Test
  @DisplayName("Should give a customer the customer role and nothing else")
  void shouldBuildCustomerPrincipal() {
    // when
    AuthenticatedPrincipal principal = factory.forCustomer(activeCustomer());

    // then
    assertThat(principal.id()).isEqualTo(CUSTOMER_ID);
    assertThat(principal.email()).isEqualTo(CUSTOMER_EMAIL);
    assertThat(principal.authorities()).containsExactly("ROLE_CUSTOMER");
  }

  @ParameterizedTest(name = "role {0}")
  @DisplayName("Should give a staff member exactly the authority of their own role")
  @EnumSource(StaffRole.class)
  void shouldBuildStaffPrincipal(StaffRole role) {
    // when
    AuthenticatedPrincipal principal = factory.forStaff(activeStaff(role));

    // then
    assertThat(principal.id()).isEqualTo(STAFF_ID);
    assertThat(principal.email()).isEqualTo(STAFF_EMAIL);
    assertThat(principal.authorities()).containsExactly("ROLE_" + role.name());
  }

  @Test
  @DisplayName("Should never give a customer a staff authority")
  void shouldNotGrantStaffAuthoritiesToCustomers() {
    // when
    AuthenticatedPrincipal principal = factory.forCustomer(activeCustomer());

    // then
    assertThat(principal.authorities()).doesNotContain("ROLE_ADMIN", "ROLE_MANAGER");
  }
}
