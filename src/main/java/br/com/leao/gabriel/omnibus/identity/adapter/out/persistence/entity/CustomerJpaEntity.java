package br.com.leao.gabriel.omnibus.identity.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * Entidade JPA que representa o perfil de cliente.
 */
@Getter
@Setter
@Entity
@Table(name = "customer_profiles")
@PrimaryKeyJoinColumn(name = "id")
@DiscriminatorValue("CUSTOMER")
public class CustomerJpaEntity extends UserJpaEntity {

  @Column(nullable = false, name = "birth_date")
  private LocalDate birthDate;

  @Column(nullable = true, name = "photo_url")
  private String photoUrl;
}
