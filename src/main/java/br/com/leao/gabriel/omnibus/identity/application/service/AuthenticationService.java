package br.com.leao.gabriel.omnibus.identity.application.service;

import br.com.leao.gabriel.omnibus.identity.application.factory.AuthenticatedPrincipalFactory;
import br.com.leao.gabriel.omnibus.identity.application.usecase.LoginUseCase;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidCredentialsException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Customer;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.CustomerRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.JwtTokenIssuerPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Trata a validação de credenciais e a emissão de tokens de acesso para contas de clientes e
 * colaboradores.
 *
 * <p>O tipo de conta não é conhecido previamente pelo chamador: este serviço busca o e-mail em
 * {@link CustomerRepositoryPort} e em {@link StaffRepositoryPort} para identificar qual tipo de
 * conta está autenticando.
 */
@Service
@RequiredArgsConstructor
public class AuthenticationService implements LoginUseCase {

  static final String DUMMY_PASSWORD_HASH =
      "$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E2p3n0q9n0q9n0q9n0q9n0q9n0q9";

  private final CustomerRepositoryPort customerRepository;
  private final StaffRepositoryPort staffRepository;
  private final PasswordEncoderPort passwordEncoder;
  private final JwtTokenIssuerPort tokenIssuer;
  private final AuthenticatedPrincipalFactory authenticatedPrincipalFactory;

  /**
   * Autentica uma conta de cliente ou colaborador e emite um token de acesso.
   *
   * @param email       endereço de e-mail do usuário
   * @param rawPassword senha em texto claro informada
   * @return um token de acesso assinado
   * @throws InvalidCredentialsException quando as credenciais são inválidas ou a conta não está
   *                                     ativa
   */
  @Override
  public String execute(String email, String rawPassword) {
    var customer = customerRepository.findByEmail(email);
    if (customer.isPresent()) {
      return authenticateCustomer(customer.get(), rawPassword);
    }

    var staff = staffRepository.findByEmail(email);
    if (staff.isPresent()) {
      return authenticateStaff(staff.get(), rawPassword);
    }

    passwordEncoder.matches(rawPassword, DUMMY_PASSWORD_HASH);
    throw new InvalidCredentialsException();
  }

  private String authenticateCustomer(Customer customer, String rawPassword) {
    validateCredentials(rawPassword, customer.getPasswordHash(), customer.getStatus());
    return tokenIssuer.issueAccessToken(authenticatedPrincipalFactory.forCustomer(customer));
  }

  private String authenticateStaff(Staff staff, String rawPassword) {
    validateCredentials(rawPassword, staff.getPasswordHash(), staff.getStatus());
    return tokenIssuer.issueAccessToken(authenticatedPrincipalFactory.forStaff(staff));
  }

  private void validateCredentials(String rawPassword, String passwordHash, UserStatus status) {
    String hashToCheck = passwordHash != null ? passwordHash : DUMMY_PASSWORD_HASH;
    boolean passwordMatches = passwordEncoder.matches(rawPassword, hashToCheck);
    boolean accountIsUsable = status == UserStatus.ACTIVE && passwordHash != null;
    if (!passwordMatches || !accountIsUsable) {
      throw new InvalidCredentialsException();
    }
  }
}
