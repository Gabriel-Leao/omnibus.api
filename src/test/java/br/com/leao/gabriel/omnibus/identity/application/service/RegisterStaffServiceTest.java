package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.EMPLOYEE_CODE;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.HIRED_AT;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedEmployeeCodeException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.DuplicatedStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidStaffEmailException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffDepartment;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.event.StaffVerificationEmailEvent;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
class RegisterStaffServiceTest {

  private static final String COMPANY_DOMAIN = "@omnibus.com";
  private static final String ACTIVATION_TOKEN = "plain-activation-token";

  @Mock private StaffRepositoryPort staffRepository;
  @Mock private VerificationTokenIssuer verificationTokenIssuer;
  @Mock private ApplicationEventPublisher eventPublisher;

  private RegisterStaffService service;

  @BeforeEach
  void setUp() {
    service = new RegisterStaffService(staffRepository, verificationTokenIssuer, eventPublisher);
    ReflectionTestUtils.setField(service, "emailPrefix", COMPANY_DOMAIN);
  }

  @Test
  @DisplayName("Should save the staff member pending activation and without password")
  void shouldSaveStaffPendingActivationWithoutPassword() {
    // given
    givenValidNewStaff();

    // when
    register(STAFF_EMAIL, EMPLOYEE_CODE);

    // then
    ArgumentCaptor<Staff> saved = ArgumentCaptor.forClass(Staff.class);
    verify(staffRepository).save(saved.capture());
    Staff staff = saved.getValue();
    assertThat(staff.getStatus()).isEqualTo(UserStatus.PENDING_ACTIVATION);
    assertThat(staff.getPasswordHash()).isNull();
    assertThat(staff.getName()).isEqualTo(STAFF_NAME);
    assertThat(staff.getEmail()).isEqualTo(STAFF_EMAIL);
    assertThat(staff.getRole()).isEqualTo(StaffRole.EDITOR);
    assertThat(staff.getEmployeeCode()).isEqualTo(EMPLOYEE_CODE);
    assertThat(staff.getDepartment()).isEqualTo(StaffDepartment.CATALOG);
    assertThat(staff.getHiredAt()).isEqualTo(HIRED_AT);
  }

  @Test
  @DisplayName("Should issue the activation token for the staff member that was just saved")
  void shouldIssueActivationTokenForSavedStaff() {
    // given
    givenValidNewStaff();

    // when
    register(STAFF_EMAIL, EMPLOYEE_CODE);

    // then
    verify(verificationTokenIssuer).issueStaffActivationToken(STAFF_ID);
  }

  @Test
  @DisplayName("Should send the plain token in the event, so the link built from it works")
  void shouldPublishEventCarryingThePlainToken() {
    // given
    givenValidNewStaff();

    // when
    register(STAFF_EMAIL, EMPLOYEE_CODE);

    // then
    verify(eventPublisher)
        .publishEvent(
            new StaffVerificationEmailEvent(
                STAFF_EMAIL,
                STAFF_NAME,
                ACTIVATION_TOKEN,
                TokenType.ACCOUNT_ACTIVATION.getEmailSubject(),
                TokenType.ACCOUNT_ACTIVATION.getEmailTag()));
  }

  @Test
  @DisplayName("Should reject an email address that does not belong to the company")
  void shouldRejectEmailOutsideTheCompany() {
    // when / then
    assertThatThrownBy(() -> register("joao.silva@gmail.com", EMPLOYEE_CODE))
        .isInstanceOf(InvalidStaffEmailException.class);
    verify(staffRepository, never()).save(any());
    verifyNoInteractions(verificationTokenIssuer, eventPublisher);
  }

  @Test
  @DisplayName("Should reject an email address already used by another staff member")
  void shouldRejectDuplicatedEmail() {
    // given
    when(staffRepository.existsByEmail(STAFF_EMAIL)).thenReturn(true);

    // when / then
    assertThatThrownBy(() -> register(STAFF_EMAIL, EMPLOYEE_CODE))
        .isInstanceOf(DuplicatedStaffEmailException.class);
    verify(staffRepository, never()).save(any());
    verifyNoInteractions(verificationTokenIssuer, eventPublisher);
  }

  @Test
  @DisplayName("Should reject an employee code already used by another staff member")
  void shouldRejectDuplicatedEmployeeCode() {
    // given
    when(staffRepository.existsByEmail(STAFF_EMAIL)).thenReturn(false);
    when(staffRepository.existsByEmployeeCode(EMPLOYEE_CODE)).thenReturn(true);

    // when / then
    assertThatThrownBy(() -> register(STAFF_EMAIL, EMPLOYEE_CODE))
        .isInstanceOf(DuplicatedEmployeeCodeException.class);
    verify(staffRepository, never()).save(any());
    verifyNoInteractions(verificationTokenIssuer, eventPublisher);
  }

  @Test
  @DisplayName("Should run in one transaction so that no email goes out for a rolled back signup")
  void shouldRunInATransaction() throws NoSuchMethodException {
    // when
    var method =
        RegisterStaffService.class.getMethod(
            "execute",
            String.class,
            String.class,
            StaffRole.class,
            String.class,
            StaffDepartment.class,
            LocalDate.class);

    // then
    assertThat(method.getAnnotation(Transactional.class)).isNotNull();
  }

  private void register(String email, String employeeCode) {
    service.execute(
        STAFF_NAME, email, StaffRole.EDITOR, employeeCode, StaffDepartment.CATALOG, HIRED_AT);
  }

  private void givenValidNewStaff() {
    when(staffRepository.existsByEmail(STAFF_EMAIL)).thenReturn(false);
    when(staffRepository.existsByEmployeeCode(EMPLOYEE_CODE)).thenReturn(false);
    when(staffRepository.save(any(Staff.class)))
        .thenAnswer(invocation -> persisted(invocation.getArgument(0)));
    when(verificationTokenIssuer.issueStaffActivationToken(STAFF_ID)).thenReturn(ACTIVATION_TOKEN);
  }

  private static Staff persisted(Staff staff) {
    Instant now = Instant.now();
    return Staff.reconstruct(
        STAFF_ID,
        staff.getName(),
        staff.getEmail(),
        staff.getPasswordHash(),
        staff.getStatus(),
        now,
        now,
        null,
        staff.getRole(),
        staff.getEmployeeCode(),
        staff.getDepartment(),
        staff.getHiredAt());
  }
}
