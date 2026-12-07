package com.auth.user.helpers;

import com.auth.core.domain.User;
import com.auth.core.domain.enums.UserRole;
import com.auth.core.domain.enums.UserStatus;
import com.auth.user.adapters.inbound.input.UserRequestDto;

import java.time.LocalDate;
import java.util.UUID;

public final class UserTestHelper {

    private UserTestHelper() {}

    public static User getUserDomain(final UUID id, final String cpf, final String email) {
        return User.builder()
                .id(id)
                .cpf(cpf)
                .email(email)
                .userRole(UserRole.ADMIN)
                .birthDate(LocalDate.of(2001, 10, 26))
                .createdAt(LocalDate.now().atStartOfDay())
                .firstName("Mark")
                .lastName("Oliveira")
                .status(UserStatus.ACTIVE)
                .password("xyz12345678")
                .build();
    }

    public static UserRequestDto getUserRequestDto(final String cpf, final String email) {
        return UserRequestDto.builder()
            .cpf(cpf)
            .email(email)
            .userRole(UserRole.ADMIN)
            .birthDate(LocalDate.of(2001, 10, 26))
            .firstName("Mark")
            .lastName("Oliveira")
            .password("xyz12345678")
            .build();
    }
}
