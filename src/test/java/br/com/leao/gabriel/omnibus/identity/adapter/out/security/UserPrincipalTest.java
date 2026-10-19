package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class UserPrincipalTest {

  private static final String ID = "user-id";
  private static final String EMAIL = "user@example.com";
  private static final String HASH = "hashed-password";

  @Test
  @DisplayName("Should expose the customer data and the customer role")
  void shouldBuildCustomerPrincipal() {
    // when
    UserPrincipal principal = UserPrincipal.ofCustomer(ID, EMAIL, HASH, UserStatus.ACTIVE);

    // then
    assertThat(principal.getId()).isEqualTo(ID);
    assertThat(principal.getUsername()).isEqualTo(EMAIL);
    assertThat(principal.getPassword()).isEqualTo(HASH);
    assertThat(principal.getAuthorities()).extracting("authority").containsExactly("ROLE_CUSTOMER");
  }

  @Test
  @DisplayName("Should prefix the staff role with ROLE_")
  void shouldBuildStaffPrincipal() {
    // when
    UserPrincipal principal = UserPrincipal.ofStaff(ID, EMAIL, HASH, UserStatus.ACTIVE, "ADMIN");

    // then
    assertThat(principal.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should enable the account only while it is ACTIVE")
  @EnumSource(UserStatus.class)
  void shouldEnableOnlyActiveAccounts(UserStatus status) {
    // when
    UserPrincipal principal = UserPrincipal.ofCustomer(ID, EMAIL, HASH, status);

    // then
    assertThat(principal.isEnabled()).isEqualTo(status == UserStatus.ACTIVE);
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should lock suspended and banned accounts only")
  @EnumSource(UserStatus.class)
  void shouldLockSuspendedAndBannedAccounts(UserStatus status) {
    // when
    UserPrincipal principal = UserPrincipal.ofCustomer(ID, EMAIL, HASH, status);

    // then
    boolean locked = status == UserStatus.SUSPENDED || status == UserStatus.BANNED;
    assertThat(principal.isAccountNonLocked()).isEqualTo(!locked);
  }
}
