package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Spring Security representation of an authenticated account (either a {@code Customer} or a
 * {@code Staff}). This class exists solely to satisfy the {@link UserDetails} contract expected by
 * Spring Security's authentication mechanism and is intentionally confined to the
 * {@code adapter.out.security} package — the domain model never depends on it.
 */
public final class UserPrincipal implements UserDetails {

  @Getter private final String id;
  private final String email;
  private final String passwordHash;
  private final UserStatus status;
  private final List<GrantedAuthority> authorities;

  private UserPrincipal(
      String id, String email, String passwordHash, UserStatus status, String roleAuthority) {
    this.id = id;
    this.email = email;
    this.passwordHash = passwordHash;
    this.status = status;
    this.authorities = List.of(new SimpleGrantedAuthority(roleAuthority));
  }

  /**
   * Builds a principal representing an authenticated {@code Customer}.
   */
  public static UserPrincipal ofCustomer(
      String id, String email, String passwordHash, UserStatus status) {
    return new UserPrincipal(id, email, passwordHash, status, "ROLE_CUSTOMER");
  }

  /**
   * Builds a principal representing an authenticated {@code Staff} member.
   */
  public static UserPrincipal ofStaff(
      String id, String email, String passwordHash, UserStatus status, String staffRole) {
    return new UserPrincipal(id, email, passwordHash, status, "ROLE_" + staffRole);
  }

  /**
   * Returns the authorities granted to the authenticated account.
   *
   * @return the granted authorities
   */
  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return authorities;
  }

  /**
   * Returns the password hash associated with the account.
   *
   * @return the password hash
   */
  @Override
  public String getPassword() {
    return passwordHash;
  }

  /**
   * Returns the account email used as the username.
   *
   * @return the account email
   */
  @Override
  public String getUsername() {
    return email;
  }

  /**
   * Indicates whether the account is not locked.
   *
   * <p>An account counts as locked when it has been suspended or banned.
   *
   * @return {@code false} when the account is suspended or banned, otherwise {@code true}
   */
  @Override
  public boolean isAccountNonLocked() {
    return status != UserStatus.SUSPENDED && status != UserStatus.BANNED;
  }

  /**
   * Indicates whether the account is enabled.
   *
   * <p>Only active accounts are enabled. An account that is still pending activation, pending
   * deletion, suspended or banned is not.
   *
   * @return {@code true} when the account status is active
   */
  @Override
  public boolean isEnabled() {
    return status == UserStatus.ACTIVE;
  }

  /**
   * Indicates whether the account has not expired.
   *
   * @return {@code true} because account expiration is not modelled here
   */
  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  /**
   * Indicates whether the credentials have not expired.
   *
   * @return {@code true} because credential expiration is not modelled here
   */
  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }
}
