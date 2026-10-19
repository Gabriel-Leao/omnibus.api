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
 * Base JPA entity representing persisted user account data.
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
   * Stamps both audit timestamps when the entity is first inserted.
   *
   * <p>Any values set beforehand are replaced, so {@code createdAt} always reflects the moment of
   * insertion.
   */
  @PrePersist
  private void prePersist() {
    createdAt = Instant.now();
    updatedAt = Instant.now();
  }

  /**
   * Refreshes {@code updatedAt} whenever the entity is updated.
   *
   * <p>{@code createdAt} is left untouched.
   */
  @PreUpdate
  private void preUpdate() {
    updatedAt = Instant.now();
  }
}
