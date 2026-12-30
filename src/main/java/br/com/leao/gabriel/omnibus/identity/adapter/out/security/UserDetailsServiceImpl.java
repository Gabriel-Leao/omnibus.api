package br.com.leao.gabriel.omnibus.identity.adapter.out.security;

import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

/**
 * Carrega dados de usuário para o mecanismo de autenticação do Spring Security. Do ponto de vista
 * do domínio, é um adaptador de saída: é invocado pelo framework de segurança para buscar os dados
 * externos necessários à autenticação, e não pelo código de aplicação.
 */
@Component
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

  private final CustomerRepositoryPort customerRepository;
  private final StaffRepositoryPort staffRepository;

  /**
   * Carrega os detalhes de usuário associados a um endereço de e-mail.
   *
   * @param email endereço de e-mail usado na autenticação
   * @return os detalhes de usuário correspondentes do Spring Security
   * @throws UsernameNotFoundException quando nenhuma conta correspondente é encontrada
   */
  @Override
  public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
    return customerRepository
        .findByEmail(email)
        .<UserDetails>map(
            c ->
                UserPrincipal.ofCustomer(
                    c.getId(), c.getEmail(), c.getPasswordHash(), c.getStatus()))
        .or(
            () ->
                staffRepository
                    .findByEmail(email)
                    .map(
                        s ->
                            UserPrincipal.ofStaff(
                                s.getId(),
                                s.getEmail(),
                                s.getPasswordHash(),
                                s.getStatus(),
                                s.getRole().name())))
        .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));
  }
}
