package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Representação do Spring Security de uma conta autenticada ({@code Customer} ou {@code Staff}).
 * Existe apenas para satisfazer o contrato {@link UserDetails} esperado pelo mecanismo de
 * autenticação do Spring Security e é confinada ao pacote {@code adapter.out.security} — o modelo
 * de domínio nunca depende dela.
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
   * Constrói um principal representando um {@code Customer} autenticado.
   */
  public static UserPrincipal ofCustomer(
      String id, String email, String passwordHash, UserStatus status) {
    return new UserPrincipal(id, email, passwordHash, status, "ROLE_CUSTOMER");
  }

  /**
   * Constrói um principal representando um membro de {@code Staff} autenticado.
   */
  public static UserPrincipal ofStaff(
      String id, String email, String passwordHash, UserStatus status, String staffRole) {
    return new UserPrincipal(id, email, passwordHash, status, "ROLE_" + staffRole);
  }

  /**
   * Retorna as authorities concedidas à conta autenticada.
   *
   * @return as authorities concedidas
   */
  @Override
  public Collection<? extends GrantedAuthority> getAuthorities() {
    return authorities;
  }

  /**
   * Retorna o hash de senha associado à conta.
   *
   * @return o hash de senha
   */
  @Override
  public String getPassword() {
    return passwordHash;
  }

  /**
   * Retorna o e-mail da conta usado como nome de usuário.
   *
   * @return o e-mail da conta
   */
  @Override
  public String getUsername() {
    return email;
  }

  /**
   * Indica se a conta não está bloqueada.
   *
   * <p>Uma conta é considerada bloqueada quando está suspensa ou banida.
   *
   * @return {@code false} quando a conta estiver suspensa ou banida, caso contrário {@code true}
   */
  @Override
  public boolean isAccountNonLocked() {
    return status != UserStatus.SUSPENDED && status != UserStatus.BANNED;
  }

  /**
   * Indica se a conta está habilitada.
   *
   * <p>Apenas contas ativas estão habilitadas. Contas pendentes de ativação, pendentes de exclusão,
   * suspensas ou banidas não estão.
   *
   * @return {@code true} quando o status da conta for ativo
   */
  @Override
  public boolean isEnabled() {
    return status == UserStatus.ACTIVE;
  }

  /**
   * Indica se a conta não está expirada.
   *
   * @return {@code true} pois expiração de conta não é modelada aqui
   */
  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  /**
   * Indica se as credenciais não estão expiradas.
   *
   * @return {@code true} pois expiração de credenciais não é modelada aqui
   */
  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }
}
