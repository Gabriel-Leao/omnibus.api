package br.com.leao.gabriel.omnibus.identity.application.service;

import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_EMAIL;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_ID;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.STAFF_NAME;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.pendingStaff;
import static br.com.leao.gabriel.omnibus.identity.IdentityFixtures.staff;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.leao.gabriel.omnibus.identity.IdentityFixtures;
import br.com.leao.gabriel.omnibus.identity.domain.exception.InvalidActivationTokenException;
import br.com.leao.gabriel.omnibus.identity.domain.model.Staff;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.TokenType;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import br.com.leao.gabriel.omnibus.identity.domain.model.UserToken;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.ActivationTokenGeneratorPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.PasswordEncoderPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.StaffRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.domain.port.out.UserTokenRepositoryPort;
import br.com.leao.gabriel.omnibus.identity.event.StaffRegisterEvent;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
class ActivateStaffServiceTest {

  private static final String PLAIN_TOKEN = "plain-activation-token";
  private static final String TOKEN_HASH = "hash-of-activation-token";
  private static final String RAW_PASSWORD = "Password@123";
  private static final String ENCODED_PASSWORD = "encoded-password";
  private static final String GENERIC_MESSAGE = "Invalid or expired activation token";

  @Mock private ActivationTokenGeneratorPort tokenGenerator;
  @Mock private UserTokenRepositoryPort tokenRepository;
  @Mock private StaffRepositoryPort staffRepository;
  @Mock private PasswordEncoderPort passwordEncoder;
  @Mock private ApplicationEventPublisher eventPublisher;

  private ActivateStaffService service;

  @BeforeEach
  void setUp() {
    service =
        new ActivateStaffService(
            tokenGenerator, tokenRepository, staffRepository, passwordEncoder, eventPublisher);
  }

  @Test
  @DisplayName("Should look the token up by the hash of the plain token")
  void shouldLookUpTokenByHash() {
    // given
    givenValidToken();
    givenStaff(pendingStaff());

    // when
    service.execute(PLAIN_TOKEN, RAW_PASSWORD);

    // then
    verify(tokenRepository).findActiveByTokenHash(TOKEN_HASH, TokenType.ACCOUNT_ACTIVATION);
  }

  @Test
  @DisplayName("Should activate the staff member with the encoded password, never the raw one")
  void shouldActivateStaffWithEncodedPassword() {
    // given
    givenValidToken();
    givenStaff(pendingStaff());

    // when
    service.execute(PLAIN_TOKEN, RAW_PASSWORD);

    // then
    ArgumentCaptor<Staff> saved = ArgumentCaptor.forClass(Staff.class);
    verify(staffRepository).save(saved.capture());
    assertThat(saved.getValue().getStatus()).isEqualTo(UserStatus.ACTIVE);
    assertThat(saved.getValue().getPasswordHash()).isEqualTo(ENCODED_PASSWORD);
    assertThat(saved.getValue().getPasswordHash()).isNotEqualTo(RAW_PASSWORD);
    assertThat(saved.getValue().getId()).isEqualTo(STAFF_ID);
  }

  @Test
  @DisplayName("Should consume the token so the same link cannot be used twice")
  void shouldRevokeTheTokenAfterUse() {
    // given
    givenValidToken();
    givenStaff(pendingStaff());

    // when
    service.execute(PLAIN_TOKEN, RAW_PASSWORD);

    // then
    ArgumentCaptor<UserToken> saved = ArgumentCaptor.forClass(UserToken.class);
    verify(tokenRepository).save(saved.capture());
    assertThat(saved.getValue().getTokenStatus()).isEqualTo(TokenStatus.REVOKED);
    assertThat(saved.getValue().isUsable()).isFalse();
  }

  @Test
  @DisplayName("Should publish the welcome event only after activating")
  void shouldPublishWelcomeEvent() {
    // given
    givenValidToken();
    givenStaff(pendingStaff());

    // when
    service.execute(PLAIN_TOKEN, RAW_PASSWORD);

    // then
    verify(eventPublisher).publishEvent(new StaffRegisterEvent(STAFF_EMAIL, STAFF_NAME));
  }

  @Test
  @DisplayName("Should reject an unknown, expired or already used token")
  void shouldRejectUnknownToken() {
    // given
    when(tokenGenerator.hash(PLAIN_TOKEN)).thenReturn(TOKEN_HASH);
    when(tokenRepository.findActiveByTokenHash(TOKEN_HASH, TokenType.ACCOUNT_ACTIVATION))
        .thenReturn(Optional.empty());

    // when / then
    assertThatThrownBy(() -> service.execute(PLAIN_TOKEN, RAW_PASSWORD))
        .isInstanceOf(InvalidActivationTokenException.class)
        .hasMessage(GENERIC_MESSAGE);
    verifyNoInteractions(staffRepository, passwordEncoder, eventPublisher);
    verify(tokenRepository, never()).save(any());
  }

  @Test
  @DisplayName("Should reject a token that does not belong to a staff account")
  void shouldRejectTokenOfAnotherKindOfAccount() {
    // given
    givenValidToken();
    when(staffRepository.findById(UUID.fromString(STAFF_ID))).thenReturn(Optional.empty());

    // when / then
    assertThatThrownBy(() -> service.execute(PLAIN_TOKEN, RAW_PASSWORD))
        .isInstanceOf(InvalidActivationTokenException.class)
        .hasMessage(GENERIC_MESSAGE);
    verify(tokenRepository, never()).save(any());
    verify(staffRepository, never()).save(any());
    verifyNoInteractions(passwordEncoder, eventPublisher);
  }

  @ParameterizedTest(name = "status {0}")
  @DisplayName("Should reject a valid token when the staff member is not awaiting activation")
  @EnumSource(
      value = UserStatus.class,
      names = "PENDING_ACTIVATION",
      mode = EnumSource.Mode.EXCLUDE)
  void shouldRejectStaffThatIsNotPending(UserStatus status) {
    // given
    givenValidToken();
    givenStaff(staff(status, StaffRole.VIEWER));

    // when / then
    assertThatThrownBy(() -> service.execute(PLAIN_TOKEN, RAW_PASSWORD))
        .isInstanceOf(InvalidActivationTokenException.class)
        .hasMessage(GENERIC_MESSAGE);
    verify(tokenRepository, never()).save(any());
    verify(staffRepository, never()).save(any());
    verifyNoInteractions(passwordEncoder, eventPublisher);
  }

  @Test
  @DisplayName("Should run in one transaction so that a failure does not consume the token")
  void shouldRunInATransaction() throws NoSuchMethodException {
    // when
    var method = ActivateStaffService.class.getMethod("execute", String.class, String.class);

    // then
    assertThat(method.getAnnotation(Transactional.class)).isNotNull();
  }

  private void givenValidToken() {
    when(tokenGenerator.hash(PLAIN_TOKEN)).thenReturn(TOKEN_HASH);
    when(tokenRepository.findActiveByTokenHash(TOKEN_HASH, TokenType.ACCOUNT_ACTIVATION))
        .thenReturn(
            Optional.of(
                IdentityFixtures.activeToken(STAFF_ID, TOKEN_HASH, TokenType.ACCOUNT_ACTIVATION)));
  }

  private void givenStaff(Staff staff) {
    when(staffRepository.findById(UUID.fromString(STAFF_ID))).thenReturn(Optional.of(staff));
    if (staff.getStatus() == UserStatus.PENDING_ACTIVATION) {
      when(passwordEncoder.encode(RAW_PASSWORD)).thenReturn(ENCODED_PASSWORD);
    }
  }
}
