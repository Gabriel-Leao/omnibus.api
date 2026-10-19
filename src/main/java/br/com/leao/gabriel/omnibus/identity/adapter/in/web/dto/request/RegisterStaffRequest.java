package br.com.leao.gabriel.omnibus.identity.adapter.in.web.dto.request;

import br.com.leao.gabriel.omnibus.identity.domain.model.StaffDepartment;
import br.com.leao.gabriel.omnibus.identity.domain.model.StaffRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Represents and validates the data required to register a staff member.
 *
 * @param name         the name
 * @param email        the email
 * @param role         the role
 * @param employeeCode the employeeCode
 * @param department   the department
 * @param hiredAt      the hiredAt
 */
@Schema(description = "Data required to register a staff member")
public record RegisterStaffRequest(
    @Schema(description = "Full name", example = "João Silva")
        @NotBlank(message = "Name can't be empty")
        @Size(min = 3, max = 150, message = "name must have between 3 and 150 characters")
        String name,
    @Schema(description = "Email address", example = "joao.silva@exemplo.com")
        @NotBlank(message = "Email can't be empty")
        @Email(message = "Invalid e-mail")
        @Size(max = 200, message = "Email should have at most 200 characters")
        String email,
    @Schema(description = "Staff role", example = "VIEWER")
        @NotNull(message = "Role can't be empty")
        StaffRole role,
    @NotBlank(message = "Employee code can't be empty") String employeeCode,
    @Schema(description = "Staff department") @NotNull(message = "Department can't be empty")
        StaffDepartment department,
    @NotNull(message = "Hired at can't be empty")
        @PastOrPresent(message = "hired at should be a past or present date")
        LocalDate hiredAt) {}
