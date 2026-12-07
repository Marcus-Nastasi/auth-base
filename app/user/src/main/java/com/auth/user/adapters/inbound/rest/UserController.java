package com.auth.user.adapters.inbound.rest;

import com.auth.core.domain.PageResponse;
import com.auth.core.domain.User;
import com.auth.core.domain.enums.UserRole;
import com.auth.core.domain.enums.UserStatus;
import com.auth.core.exceptions.ForbiddenException;
import com.auth.core.ports.outbound.auth.PersonalizedTokenPort;
import com.auth.core.ports.inbound.auth.HttpInterceptor;
import com.auth.core.ports.inbound.user.UserUseCasePort;
import com.auth.core.shared.Logger;
import com.auth.user.adapters.inbound.input.UserRequestDto;
import com.auth.user.adapters.inbound.input.UserUpdateRequestDto;
import com.auth.user.adapters.inbound.mappers.UserRequestMapper;
import com.auth.user.adapters.inbound.mappers.UserResponseMapper;
import com.auth.user.adapters.inbound.output.SuperSetResponseDto;
import com.auth.user.adapters.inbound.output.UserByIdResponseDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.TEXT_HTML_VALUE;

@Validated
@RestController
@RequestMapping(value = "/api/v1/users")
public class UserController {

    private static final String LOG_CODE = "USER-CONTROLLER";

    private final UserUseCasePort useCase;
    private final HttpInterceptor idEqualsOrAdminInterceptor;
    private final JwtDecoder jwtDecoder;
    private final PersonalizedTokenPort emailConfirmationTokenPortImpl;

    @Autowired
    public UserController(final UserUseCasePort useCase,
                          @Qualifier("IdEqualsOrAdminInterceptor")
                          final HttpInterceptor idEqualsOrAdminInterceptor,
                          final JwtDecoder jwtDecoder,
                          @Qualifier("emailConfirmationTokenPortImpl")
                          final PersonalizedTokenPort emailConfirmationTokenPortImpl) {
        this.useCase = useCase;
        this.idEqualsOrAdminInterceptor = idEqualsOrAdminInterceptor;
        this.jwtDecoder = jwtDecoder;
        this.emailConfirmationTokenPortImpl = emailConfirmationTokenPortImpl;
    }

    @GetMapping(produces = APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('SCOPE_users.read') and hasAuthority('SCOPE_users.admin')")
    public ResponseEntity<PageResponse<UserByIdResponseDto>> getAll(@RequestParam(value = "page") final int page,
                                                                    @RequestParam(value = "size") final int size,
                                                                    @RequestParam(value = "email", required = false)
                                                                        final String email,
                                                                    @RequestParam(value = "cpf", required = false)
                                                                        final String cpf,
                                                                    @RequestParam(value = "first_name", required = false)
                                                                        final String firstName,
                                                                    @RequestParam(value = "last_name", required = false)
                                                                        final String lastName,
                                                                    @RequestParam(value = "birth_date", required = false)
                                                                        final LocalDate birthDate,
                                                                    @RequestParam(value = "status", required = false)
                                                                        final UserStatus status,
                                                                    @RequestParam(value = "role", required = false)
                                                                        final UserRole role,
                                                                    final HttpServletRequest httpServletRequest) {
        final PageResponse<User> result = useCase.findAll(
                page,
                size,
                email,
                cpf,
                firstName,
                lastName,
                birthDate,
                status,
                role
        );

        final PageResponse<UserByIdResponseDto> response = PageResponse.<UserByIdResponseDto>builder()
            .page(result.page())
            .size(result.size())
            .nextPage(result.nextPage())
            .nextPageLink(httpServletRequest.getRequestURL().toString()+"?page="+result.nextPage()+"&size="+size)
            .data(result.data().stream()
                .map(UserResponseMapper.INSTANCE::toUserByIdResponse)
                .collect(Collectors.toSet()))
            .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping(value = "/{id}", produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<SuperSetResponseDto<UserByIdResponseDto>> getById(@PathVariable("id") UUID userId,
                                                                            @RequestHeader(value = "Authorization") String token) {
        idEqualsOrAdminInterceptor.validate(new Object[]{userId, token});
        final User user = useCase.findById(userId);
        return ResponseEntity.ok(new SuperSetResponseDto<>(UserResponseMapper.INSTANCE.toUserByIdResponse(user)));
    }

    @PostMapping(produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<SuperSetResponseDto<UserByIdResponseDto>> registre(@RequestBody @Valid UserRequestDto dto) {
        final User user = useCase.save(UserRequestMapper.INSTANCE.toDomain(dto));
        final var response = new SuperSetResponseDto<>(UserResponseMapper.INSTANCE.toUserByIdResponse(user));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping(value = "/activate", produces = TEXT_HTML_VALUE)
    public ResponseEntity<String> activate(@RequestParam("token") final String token) {
        try {
            emailConfirmationTokenPortImpl.validate(token);

            final Jwt d = jwtDecoder.decode(token);
            final String email = d.getClaim("email");
            final UUID userId = UUID.fromString(d.getSubject());

            final User user = useCase.activate(email, userId);

            final var responseMessage = String.format("""
                <h2>Seu e-mail %s está ativo, feche a aba e faça o login.</h2>
            """, user.getEmail());

            return ResponseEntity.accepted().body(responseMessage);
        } catch (final JwtException e) {
            Logger.error(LOG_CODE, "Error decoding token", e.getMessage(), e);
            throw new ForbiddenException(e.getMessage(), e);
        } catch (final IllegalArgumentException e) {
            Logger.error(LOG_CODE, "Sub is not UUID", e.getMessage(), e);
            throw new ForbiddenException("Sub is not UUID", e);
        } catch (final Exception e) {
            Logger.error(LOG_CODE, "Generic error activating email", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping(value = "/resend", produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<String> resendEmail(@RequestParam("email") String email) {
        try {
            useCase.resendEmail(email);
            return ResponseEntity.accepted().build();
        } catch (final Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping(value = "/inactivate", produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<SuperSetResponseDto<UserByIdResponseDto>> inactivate(@RequestParam("email") String email) {
        final User user = useCase.inactivate(email);
        return ResponseEntity.ok(new SuperSetResponseDto<>(UserResponseMapper.INSTANCE.toUserByIdResponse(user)));
    }

    @PatchMapping(value = "/{id}", produces = APPLICATION_JSON_VALUE)
    public ResponseEntity<SuperSetResponseDto<UserByIdResponseDto>> update(@PathVariable("id") UUID id,
                                                                           @RequestBody @Valid UserUpdateRequestDto userUpdateRequestDto,
                                                                           @RequestHeader(value = "Authorization") String token) {
        idEqualsOrAdminInterceptor.validate(new Object[]{id, token});

        final User userReceived = UserRequestMapper.INSTANCE.toDomain(userUpdateRequestDto);
        userReceived.setId(id);

        final User updated = useCase.save(userReceived);

        final var response = new SuperSetResponseDto<UserByIdResponseDto>(
                UserResponseMapper.INSTANCE.toUserByIdResponse(updated)
        );

        return ResponseEntity.accepted().body(response);
    }
}
