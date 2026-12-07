package com.auth.user.adapters.inbound.input;

import com.auth.core.annotations.ValidCpf;
import com.auth.core.annotations.ValidEmail;
import com.auth.core.domain.enums.UserRole;
import com.auth.core.domain.enums.UserStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

import java.io.Serializable;
import java.time.LocalDate;

@Builder
@JsonInclude(JsonInclude.Include.ALWAYS)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record UserUpdateRequestDto(
        @ValidEmail(message = "Invalid email")
        String email,
        String password,
        String firstName,
        String lastName,
        @ValidCpf(message = "Invalid cpf")
        String cpf,
        LocalDate birthDate,
        UserRole userRole,
        UserStatus status
) implements Serializable {}
