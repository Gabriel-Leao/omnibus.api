package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity;

import br.com.leao.gabriel.omnibus.identity.domain.model.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Entidade JPA base que representa os dados persistidos de uma conta de usuário.
 */
@Getter
@Setter
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "account_type", discriminatorType = DiscriminatorType.STRING)
public abstract class UserJpaEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false, unique = true)
  private String email;

  @Column(name = "password_hash")
  private String passwordHash;

  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  private UserStatus status;

  @Column(nullable = false, name = "created_at", updatable = false)
  private Instant createdAt;

  @Column(nullable = false, name = "updated_at")
  private Instant updatedAt;

  @Column(nullable = true, name = "deleted_at")
  private Instant deletedAt;

  /**
   * Preenche ambos os timestamps de auditoria quando a entidade é inserida pela primeira vez.
   *
   * <p>Quaisquer valores definidos anteriormente são substituídos, garantindo que {@code createdAt}
   * reflita sempre o momento da inserção.
   */
  @PrePersist
  private void prePersist() {
    createdAt = Instant.now();
    updatedAt = Instant.now();
  }

  /**
   * Atualiza {@code updatedAt} sempre que a entidade é modificada.
   *
   * <p>{@code createdAt} permanece inalterado.
   */
  @PreUpdate
  private void preUpdate() {
    updatedAt = Instant.now();
  }
}
