package com.auth.user.adapters.inbound.rest;

import com.auth.core.domain.PageResponse;
import com.auth.core.domain.User;
import com.auth.core.ports.inbound.auth.HttpInterceptor;
import com.auth.core.ports.inbound.user.UserUseCasePort;
import com.auth.core.ports.outbound.auth.PersonalizedTokenPort;
import com.auth.core.shared.Constants;
import com.auth.user.adapters.inbound.input.UserUpdateRequestDto;
import com.auth.user.helpers.UserTestHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static com.auth.core.shared.Constants.OBJECT_MAPPER;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

class UserControllerTests extends UserControllerTestBase {

   private static final String tokenString = "yJraWQiOiI2QjM3RmhON250dlNzdUpWR1FBcDFGek5uakxqdFJZem52LUg1SWQ3Z2FJIiwiYWxnIjoiUlMyNTYifQ.eyJzdWIiOiI4OTYzMzgzNS00YTQyLTQ3MDctYWZlNi1kNjdkYTgyMjE0ZmIiLCJhdWQiOiJ3ZWItY2xpZW50IiwibmJmIjoxNzg5MDE4MTY3LCJzY29wZSI6WyJ1c2Vycy5hZG1pbiIsInVzZXJzLnJlYWQiLCJ1c2Vycy53cml0ZSJdLCJpc3MiOiJodHRwOi8vbG9jYWxob3N0OjgwODAiLCJjcGYiOiI0Mzc0MzUwODg4NSIsInR5cCI6ImFjY2VzcyIsImV4cCI6MTc4OTAxOTA2NywiaWF0IjoxNzg5MDE4MTY3LCJqdGkiOiIxYzUxY2E5Yy1jZmVjLTRkZjgtODY3ZC00ZTkxNWNhNTExY2UiLCJlbWFpbCI6InZpbm5pZS5uc3RzQGdtYWlsLmNvbSJ9.neM4jSU4XozjpBAGIg6RSWZjIRDdIs9HVq2M6ZX8EWmNk_qO5ygoZAiq1unpLgnCSt4oBmyztUp3KrUGafFJYtsIpdqmbY0BCDvF-xb6o0tTcTI_qEi5ZD1arpJpQ8KQGIq66j6LocOO88YMoyjDG5q1TBTcSQeZ8DDslQ9m6ab6aJavhw2Hax8HGChpJVB5R7XNTyXyMDl8yAGJYF6pzzDkrpURlJPrqkXaaXxJID5m4NfXUgBbzxxcfapv9qeAviN7IBwPtw7YYpFG3vXpnVhGOO8ESI389PGQAMvo_0iiK6YYtgjILh7zBfYuPyx65Np2zRj5Iid4Gq3AHNAxeA";

   @MockitoBean
   private UserUseCasePort useCase;

   @MockitoBean(name = "IdEqualsOrAdminInterceptor")
   private HttpInterceptor idEqualsOrAdminInterceptor;

   @MockitoBean
   private JwtDecoder jwtDecoder;

   @MockitoBean(name = "emailConfirmationTokenPortImpl")
   private PersonalizedTokenPort emailConfirmationTokenPortImpl;

   private UUID userId;
   private String cpf;
   private String email;
   private Jwt token;

   private static Jwt buildJwt(final Map<String, Object> claims, final Map<String, Object> headers, final String sub) {
      return Jwt.withTokenValue("token")
           .subject(sub)
           .headers(c -> c.putAll(Optional.ofNullable(headers).orElse(Map.of("alg", "RSA256"))))
           .claims(stringObjectMap -> stringObjectMap.putAll(claims))
           .issuedAt(Instant.now(Constants.CLOCK))
           .expiresAt(Instant.now(Constants.CLOCK).plusSeconds(60))
           .build();
   }

   @BeforeEach
   void setUp() {
      userId = UUID.randomUUID();
      cpf = "94405382018";
      email = "test@gmail.com";
   }

   @Nested
   class GetAll {

      @Test
      void shouldThrowWhenNotAuthenticated() throws Exception {
         mockMvc.perform(get(URI.create("/api/v1/users?page=0&size=10"))
                   .contentType(MediaType.APPLICATION_JSON))
              .andExpectAll(status().isUnauthorized());
      }

      @Test
      @WithMockUser(authorities = {"SCOPE_wizard.admin"})
      void shouldThrowWhenMissingScope() throws Exception {
         mockMvc.perform(get(URI.create("/api/v1/users?page=0&size=10"))
                .contentType(MediaType.APPLICATION_JSON))
           .andExpectAll(status().isForbidden());
      }

      @Test
      @WithMockUser(authorities = {"SCOPE_users.read","SCOPE_users.write"})
      void shouldThrowWhenInsufficientScope() throws Exception {
         mockMvc.perform(get(URI.create("/api/v1/users?page=0&size=10"))
                .contentType(MediaType.APPLICATION_JSON))
           .andExpectAll(status().isForbidden());
      }

      @Test
      @WithMockUser(authorities = {"SCOPE_users.read","SCOPE_users.admin"})
      void shouldReturnUsers() throws Exception {
         final var user = UserTestHelper.getUserDomain(userId, cpf, email);
         final var pageResponse = PageResponse.<User>builder()
              .nextPage(1)
              .page(0)
              .size(10)
              .data(List.of(user))
              .build();

         when(useCase.findAll(anyInt(), anyInt(), any(), any(), any(), any(), any(), any(), any())).thenReturn(pageResponse);

         mockMvc.perform(get("/api/v1/users?page=0&size=10")
                   .contentType(MediaType.APPLICATION_JSON))
              .andExpectAll(
                   status().isOk(),
                   jsonPath("$.data").exists(),
                   jsonPath("$.data[0]").exists(),
                   jsonPath("$.data[0].id").exists(),
                   jsonPath("$.data[0].id").value(userId.toString()),
                   jsonPath("$.data[0].email").value(email),
                   jsonPath("$.data[0].cpf").value(cpf),
                   jsonPath("$.data[0].first_name").value(user.getFirstName()),
                   jsonPath("$.data[0].last_name").value(user.getLastName()),
                   jsonPath("$.data[0].birth_date").value(user.getBirthDate().toString()),
                   jsonPath("$.data[0].role").value(user.getUserRole().name()),
                   jsonPath("$.data[0].status").value(user.getStatus().name()),
                   jsonPath("$.data[0].created_at").value(user.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)),
                   jsonPath("$.data[0].updated_at").isEmpty(),
                   jsonPath("$.data[0].inactivated_at").isEmpty()
              );
      }
   }

   @Nested
   class GetById {

      @Test
      void shouldThrowWhenNotAuthenticated() throws Exception {
         mockMvc.perform(get(URI.create("/api/v1/users/1c4f5298-632b-4e1b-b78f-8d26451e0481"))
                      .contentType(MediaType.APPLICATION_JSON))
              .andExpectAll(status().isUnauthorized());
      }

      @Test
      void shouldReturnUserById() throws Exception {
         final var user = UserTestHelper.getUserDomain(userId, cpf, email);
         final var tkn = buildJwt(
              Map.of("scopes", "users.read", "email", "vinnie.nsts@gmail.com"),
              null,
              user.getId().toString()
         );

         when(jwtDecoder.decode(anyString())).thenReturn(tkn);
         when(useCase.findById(any(UUID.class))).thenReturn(user);
         doNothing().when(idEqualsOrAdminInterceptor).validate(any(Object[].class));

         mockMvc.perform(get(URI.create("/api/v1/users/1c4f5298-632b-4e1b-b78f-8d26451e0481"))
                   .contentType(MediaType.APPLICATION_JSON)
                   .header(HttpHeaders.AUTHORIZATION, "Bearer "+tokenString))
              .andExpectAll(
                   status().isOk(),
                   jsonPath("$.data").exists(),
                   jsonPath("$.data.id").exists(),
                   jsonPath("$.data.id").value(userId.toString()),
                   jsonPath("$.data.email").value(email),
                   jsonPath("$.data.cpf").value(cpf),
                   jsonPath("$.data.first_name").value(user.getFirstName()),
                   jsonPath("$.data.last_name").value(user.getLastName()),
                   jsonPath("$.data.birth_date").value(user.getBirthDate().toString()),
                   jsonPath("$.data.role").value(user.getUserRole().name()),
                   jsonPath("$.data.status").value(user.getStatus().name()),
                   jsonPath("$.data.created_at").value(user.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)),
                   jsonPath("$.data.updated_at").isEmpty(),
                   jsonPath("$.data.inactivated_at").isEmpty()
              );
      }
   }

   @Nested
   class Registre {

      @Test
      void shouldRegistreUser() throws Exception {
         final var user = UserTestHelper.getUserDomain(userId, cpf, email);
         final var userRequestDto = UserTestHelper.getUserRequestDto(cpf, email);

         when(useCase.save(any(User.class))).thenReturn(user);

         mockMvc.perform(post(URI.create("/api/v1/users"))
                   .contentType(MediaType.APPLICATION_JSON)
                   .content(OBJECT_MAPPER.writeValueAsString(userRequestDto)))
              .andExpectAll(
                   status().isCreated(),
                   jsonPath("$.data").exists(),
                   jsonPath("$.data.id").exists(),
                   jsonPath("$.data.id").value(userId.toString()),
                   jsonPath("$.data.email").value(email),
                   jsonPath("$.data.cpf").value(cpf),
                   jsonPath("$.data.first_name").value(user.getFirstName()),
                   jsonPath("$.data.last_name").value(user.getLastName()),
                   jsonPath("$.data.birth_date").value(user.getBirthDate().toString()),
                   jsonPath("$.data.role").value(user.getUserRole().name()),
                   jsonPath("$.data.status").value(user.getStatus().name()),
                   jsonPath("$.data.created_at").value(user.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)),
                   jsonPath("$.data.updated_at").isEmpty(),
                   jsonPath("$.data.inactivated_at").isEmpty()
              );
      }
   }

   @Nested
   class Activate {

      private final Jwt tkn = buildJwt(
              Map.of("scopes", "users.read", "email", "vinnie.nsts@gmail.com"),
              null,
              UUID.randomUUID().toString()
      );

      @Test
      void shouldThrowJwtException() throws Exception {
         doNothing().when(emailConfirmationTokenPortImpl).validate(anyString());
         when(jwtDecoder.decode(anyString())).thenThrow(JwtException.class);

         mockMvc.perform(get(URI.create("/api/v1/users/activate?token="+tokenString))).andExpectAll(status().isForbidden());
      }

      @Test
      void shouldThrowException() throws Exception {
         doNothing().when(emailConfirmationTokenPortImpl).validate(anyString());

         when(jwtDecoder.decode(anyString())).thenReturn(tkn);
         when(useCase.activate(anyString(), any(UUID.class))).thenThrow(RuntimeException.class);

         mockMvc.perform(get(URI.create("/api/v1/users/activate?token="+tkn.getTokenValue())))
              .andExpectAll(status().isInternalServerError());
      }

      @Test
      void shouldActivateUser() throws Exception {
         final var user = UserTestHelper.getUserDomain(userId, cpf, email);

         doNothing().when(emailConfirmationTokenPortImpl).validate(anyString());

         when(jwtDecoder.decode(anyString())).thenReturn(tkn);
         when(useCase.activate(anyString(), any(UUID.class))).thenReturn(user);

         mockMvc.perform(get(URI.create("/api/v1/users/activate?token="+tokenString)))
              .andExpectAll(status().isAccepted(), content().contentType("text/html;charset=UTF-8"));
      }
   }

   @Nested
   class ResendEmail {

      @Test
      @WithMockUser
      void shouldThrowWhenGenericException() throws Exception {
         doThrow(RuntimeException.class).when(useCase).resendEmail(anyString());
         mockMvc.perform(get(URI.create("/api/v1/users/resend?email="+email))).andExpectAll(status().isBadRequest());
      }

      @Test
      @WithMockUser
      void shouldThrowWhenMissingEmailParam() throws Exception {
         doNothing().when(useCase).resendEmail(anyString());
         mockMvc.perform(get(URI.create("/api/v1/users/resend"))).andExpectAll(status().isBadRequest());
      }

      @Test
      @WithMockUser
      void shouldResend() throws Exception {
         doNothing().when(useCase).resendEmail(anyString());
         mockMvc.perform(get(URI.create("/api/v1/users/resend?email="+email))).andExpectAll(status().isAccepted());
      }
   }

   @Nested
   class Inactivate {

      @Test
      @WithMockUser(authorities = {"SCOPE_users.read","SCOPE_users.admin"})
      void shouldInactivate() throws Exception {
         final var user = UserTestHelper.getUserDomain(userId, cpf, email);

         when(useCase.inactivate(anyString())).thenReturn(user);

         mockMvc.perform(get(URI.create("/api/v1/users/inactivate?email="+email))
                   .contentType(MediaType.APPLICATION_JSON))
              .andExpectAll(
                   status().isOk(),
                   jsonPath("$.data").exists(),
                   jsonPath("$.data.id").exists(),
                   jsonPath("$.data.id").value(userId.toString()),
                   jsonPath("$.data.email").value(email),
                   jsonPath("$.data.cpf").value(cpf),
                   jsonPath("$.data.first_name").value(user.getFirstName()),
                   jsonPath("$.data.last_name").value(user.getLastName()),
                   jsonPath("$.data.birth_date").value(user.getBirthDate().toString()),
                   jsonPath("$.data.role").value(user.getUserRole().name()),
                   jsonPath("$.data.status").value(user.getStatus().name()),
                   jsonPath("$.data.created_at").value(user.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)),
                   jsonPath("$.data.updated_at").isEmpty(),
                   jsonPath("$.data.inactivated_at").isEmpty()
              );
      }
   }


   @Nested
   class Update {

      @Test
      void shouldUpdateUser() throws Exception {
         final var user = UserTestHelper.getUserDomain(userId, cpf, email);
         final var updateDto = UserUpdateRequestDto.builder()
              .cpf("97943865022")
              .email("xaxaxa@gmail.com")
              .lastName("Test").build();

         when(jwtDecoder.decode(anyString())).thenReturn(buildJwt(
              Map.of("scopes", "users.read", "email", "vinnie.nsts@gmail.com"),
              null,
              user.getId().toString()
         ));
         doNothing().when(idEqualsOrAdminInterceptor).validate(any(Object[].class));
         when(useCase.save(any(User.class))).thenReturn(user);

         mockMvc.perform(patch(URI.create("/api/v1/users/"+user.getId()))
                      .header("Authorization", "Bearer qualquer-coisa")
                      .contentType(MediaType.APPLICATION_JSON)
                      .content(OBJECT_MAPPER.writeValueAsString(updateDto)))
              .andExpectAll(
                   status().isAccepted(),
                   jsonPath("$.data").exists(),
                   jsonPath("$.data.id").exists()
              );
      }
   }

}
