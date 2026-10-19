package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.CUSTOMER_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.PASSWORD_HASH;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.activeCustomer;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.customer;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.staff;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {

  @Mock private CustomerRepositoryPort customerRepository;
  @Mock private StaffRepositoryPort staffRepository;

  private UserDetailsServiceImpl service;

  @BeforeEach
  void setUp() {
    service = new UserDetailsServiceImpl(customerRepository, staffRepository);
  }

  @Test
  @DisplayName("Should load a customer with the customer role")
  void shouldLoadCustomer() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL)).thenReturn(Optional.of(activeCustomer()));

    // when
    UserDetails details = service.loadUserByUsername(CUSTOMER_EMAIL);

    // then
    assertThat(details.getUsername()).isEqualTo(CUSTOMER_EMAIL);
    assertThat(details.getPassword()).isEqualTo(PASSWORD_HASH);
    assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_CUSTOMER");
    assertThat(((UserPrincipal) details).getId()).isEqualTo(CUSTOMER_ID);
    verifyNoInteractions(staffRepository);
  }

  @Test
  @DisplayName("Should load a staff member with the authority of their role")
  void shouldLoadStaff() {
    // given
    when(customerRepository.findByEmail(STAFF_EMAIL)).thenReturn(Optional.empty());
    when(staffRepository.findByEmail(STAFF_EMAIL))
        .thenReturn(Optional.of(staff(UserStatus.ACTIVE, StaffRole.MANAGER)));

    // when
    UserDetails details = service.loadUserByUsername(STAFF_EMAIL);

    // then
    assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_MANAGER");
    assertThat(details.isEnabled()).isTrue();
  }

  @Test
  @DisplayName("Should load a banned customer as a locked account")
  void shouldLoadBannedCustomerAsLocked() {
    // given
    when(customerRepository.findByEmail(CUSTOMER_EMAIL))
        .thenReturn(Optional.of(customer(UserStatus.BANNED)));

    // when
    UserDetails details = service.loadUserByUsername(CUSTOMER_EMAIL);

    // then
    assertThat(details.isAccountNonLocked()).isFalse();
    assertThat(details.isEnabled()).isFalse();
  }

  @Test
  @DisplayName("Should fail with UsernameNotFoundException when no account has that email")
  void shouldFailForUnknownEmail() {
    // given
    when(customerRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());
    when(staffRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

    // when / then
    assertThatThrownBy(() -> service.loadUserByUsername("nobody@example.com"))
        .isInstanceOf(UsernameNotFoundException.class);
  }
}
