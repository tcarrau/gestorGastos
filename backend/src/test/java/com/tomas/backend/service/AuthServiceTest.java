package com.tomas.backend.service;

import com.tomas.backend.dto.AuthResponse;
import com.tomas.backend.dto.CreateUserRequest;
import com.tomas.backend.dto.GroupBalanceResponse;
import com.tomas.backend.dto.LoginRequest;
import com.tomas.backend.dto.TransferResponse;
import com.tomas.backend.dto.UserDebtResponse;
import com.tomas.backend.dto.UserResponse;
import com.tomas.backend.dto.UserSummary;
import com.tomas.backend.model.ExpenseGroup;
import com.tomas.backend.model.User;
import com.tomas.backend.repository.GroupMemberRepository;
import com.tomas.backend.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private GroupMemberRepository groupMemberRepository;

    @Mock
    private BalanceService balanceService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;
    private UserService userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("test-secret-key-for-unit-tests-1234567890", 3600_000L);
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
        userService = new UserService(userRepository, groupMemberRepository, balanceService, passwordEncoder);
    }

    @Test
    @DisplayName("register guarda la contraseña hasheada con BCrypt y nunca en texto plano")
    void registerHashesPasswordWithBcryptBeforeSaving() {
        String rawPassword = "MiPasswordSecreta123!";
        when(userRepository.existsByEmail("alice@mail.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 1L);
            return u;
        });

        authService.register(new CreateUserRequest("Alice", "alice@mail.com", rawPassword));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();
        assertThat(savedUser.getPasswordHash())
            .isNotNull()
            .isNotEqualTo(rawPassword)
            .doesNotContain(rawPassword)
            .startsWith("$2");
        assertThat(passwordEncoder.matches(rawPassword, savedUser.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("OtraPassword123!", savedUser.getPasswordHash())).isFalse();
    }

    @Test
    @DisplayName("Dos usuarios con la misma contraseña generan hashes BCrypt distintos (salting)")
    void registerUsesUniqueSaltPerUser() {
        String samePassword = "PasswordCompartida99!";
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 1L);
            return u;
        });

        authService.register(new CreateUserRequest("Alice", "alice@mail.com", samePassword));
        authService.register(new CreateUserRequest("Bob", "bob@mail.com", samePassword));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, org.mockito.Mockito.times(2)).save(captor.capture());

        String hash1 = captor.getAllValues().get(0).getPasswordHash();
        String hash2 = captor.getAllValues().get(1).getPasswordHash();

        assertThat(hash1).isNotEqualTo(hash2);
        assertThat(passwordEncoder.matches(samePassword, hash1)).isTrue();
        assertThat(passwordEncoder.matches(samePassword, hash2)).isTrue();
    }

    @Test
    @DisplayName("Ni la contraseña original ni el hash son visibles en AuthResponse, UserResponse, UserSummary ni en el JWT")
    void neverExposesRawPasswordOrHashInResponsesOrJwt() {
        String rawPassword = "SuperSecretPassword2026!";
        when(userRepository.existsByEmail("alice@mail.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 1L);
            return u;
        });

        AuthResponse response = authService.register(
            new CreateUserRequest("Alice", "alice@mail.com", rawPassword)
        );

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        String savedHash = captor.getValue().getPasswordHash();

        // 1. Verificar que los DTOs de respuesta no tienen ningún campo relacionado a password
        assertNoPasswordField(UserResponse.class);
        assertNoPasswordField(AuthResponse.class);
        assertNoPasswordField(UserSummary.class);

        // 2. Verificar que la representación del AuthResponse y UserResponse no contiene ni rawPassword ni el hash
        assertThat(response.toString())
            .doesNotContain(rawPassword)
            .doesNotContain(savedHash);
        assertThat(response.user().toString())
            .doesNotContain(rawPassword)
            .doesNotContain(savedHash);

        // 3. Verificar que el payload decodificado del JWT no contiene ni rawPassword ni el hash
        String[] jwtParts = response.token().split("\\.");
        assertThat(jwtParts).hasSize(3);
        String decodedPayload = new String(
            Base64.getUrlDecoder().decode(jwtParts[1]),
            StandardCharsets.UTF_8
        );
        assertThat(decodedPayload)
            .doesNotContain(rawPassword)
            .doesNotContain(savedHash)
            .doesNotContain("password");
    }

    @Test
    @DisplayName("UserService.create también hashea con BCrypt y no expone la contraseña")
    void userServiceCreateHashesPasswordAndNeverExposesIt() {
        String rawPassword = "ClaveUsuario456!";
        when(userRepository.existsByEmail("bob@mail.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 2L);
            return u;
        });

        UserResponse response = userService.create(
            new CreateUserRequest("Bob", "bob@mail.com", rawPassword)
        );

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        String savedHash = captor.getValue().getPasswordHash();

        assertThat(savedHash).isNotEqualTo(rawPassword).startsWith("$2");
        assertThat(passwordEncoder.matches(rawPassword, savedHash)).isTrue();
        assertThat(response.toString())
            .doesNotContain(rawPassword)
            .doesNotContain(savedHash);
    }

    @Test
    @DisplayName("login exitoso devuelve JWT válido y UserResponse sin contraseña")
    void loginSucceedsWithValidCredentials() {
        String rawPassword = "MiClaveCorrecta789!";
        String hashed = passwordEncoder.encode(rawPassword);
        User storedUser = new User("Alice", "alice@mail.com", hashed);
        ReflectionTestUtils.setField(storedUser, "id", 1L);

        when(userRepository.findByEmail("alice@mail.com")).thenReturn(Optional.of(storedUser));

        AuthResponse response = authService.login(new LoginRequest("alice@mail.com", rawPassword));

        assertThat(jwtService.isTokenValid(response.token())).isTrue();
        assertThat(jwtService.extractEmail(response.token())).isEqualTo("alice@mail.com");
        assertThat(jwtService.extractUserId(response.token())).isEqualTo(1L);
        assertThat(response.user().email()).isEqualTo("alice@mail.com");
        assertThat(response.toString())
            .doesNotContain(rawPassword)
            .doesNotContain(hashed);
    }

    @Test
    @DisplayName("login rechaza contraseña incorrecta con 401 sin filtrar la contraseña")
    void loginRejectsWrongPasswordWith401() {
        String rawPassword = "MiClaveCorrecta789!";
        String wrongPassword = "ClaveEquivocada000!";
        User storedUser = new User("Alice", "alice@mail.com", passwordEncoder.encode(rawPassword));
        ReflectionTestUtils.setField(storedUser, "id", 1L);

        when(userRepository.findByEmail("alice@mail.com")).thenReturn(Optional.of(storedUser));

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice@mail.com", wrongPassword)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                assertThat(rse.getReason())
                    .isEqualTo("Credenciales inválidas")
                    .doesNotContain(rawPassword)
                    .doesNotContain(wrongPassword);
            });
    }

    @Test
    @DisplayName("login rechaza email inexistente con 401 y mensaje genérico")
    void loginRejectsUnknownEmailWith401() {
        when(userRepository.findByEmail("noexiste@mail.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("noexiste@mail.com", "Cualquiera123")))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                assertThat(rse.getReason()).isEqualTo("Credenciales inválidas");
            });
    }

    @Test
    @DisplayName("findDebtsByUserId devuelve solo los grupos donde el usuario tiene deuda actual neta")
    void findDebtsByUserIdReturnsOnlyGroupsWithActualDebt() {
        UserSummary alice = new UserSummary(1L, "Alice", "alice@mail.com");
        UserSummary bob = new UserSummary(2L, "Bob", "bob@mail.com");

        ExpenseGroup g1 = new ExpenseGroup("Asado");
        ReflectionTestUtils.setField(g1, "id", 10L);
        ExpenseGroup g2 = new ExpenseGroup("Viaje");
        ReflectionTestUtils.setField(g2, "id", 20L);

        when(userRepository.existsById(1L)).thenReturn(true);
        when(groupMemberRepository.findGroupsByUserId(1L)).thenReturn(List.of(g1, g2));

        // En g1 (Asado), a Alice le deben (Bob -> Alice), así que NO tiene deuda
        when(balanceService.getGroupBalance(10L)).thenReturn(new GroupBalanceResponse(
            10L,
            List.of(),
            List.of(new TransferResponse(bob, alice, 5000L))
        ));
        // En g2 (Viaje), Alice debe 2500 a Bob
        TransferResponse debtTransfer = new TransferResponse(alice, bob, 2500L);
        when(balanceService.getGroupBalance(20L)).thenReturn(new GroupBalanceResponse(
            20L,
            List.of(),
            List.of(debtTransfer)
        ));

        List<UserDebtResponse> debts = userService.findDebtsByUserId(1L);

        assertThat(debts).containsExactly(
            new UserDebtResponse(20L, "Viaje", 2500L, List.of(debtTransfer))
        );
    }

    private static void assertNoPasswordField(Class<?> recordClass) {
        RecordComponent[] components = recordClass.getRecordComponents();
        assertThat(Arrays.stream(components).map(RecordComponent::getName))
            .noneMatch(name -> name.toLowerCase().contains("password") || name.toLowerCase().contains("hash"));
    }
}
