package com.tomas.backend.service;

import com.tomas.backend.config.JwtAuthInterceptor;
import com.tomas.backend.model.User;
import com.tomas.backend.repository.ExpenseGroupRepository;
import com.tomas.backend.repository.GroupMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityAuthorizationTest {

    @Mock
    private ExpenseGroupRepository groupRepository;

    @Mock
    private GroupMemberRepository groupMemberRepository;

    private JwtService jwtService;
    private JwtAuthInterceptor interceptor;
    private GroupAuthorizationService groupAuthorizationService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("test-secret-key-for-security-tests-123456", 3600_000L);
        interceptor = new JwtAuthInterceptor(jwtService);
        groupAuthorizationService = new GroupAuthorizationService(groupRepository, groupMemberRepository);
    }

    @Test
    @DisplayName("JwtAuthInterceptor rechaza con 401 si falta el header Authorization")
    void rejectsMissingAuthorizationHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/groups/1/expenses");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> interceptor.preHandle(request, response, new Object()))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    @DisplayName("JwtAuthInterceptor rechaza con 401 si el JWT es inválido o manipulado")
    void rejectsInvalidJwt() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/groups/1/balances");
        request.addHeader("Authorization", "Bearer token.invalido.firmado");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> interceptor.preHandle(request, response, new Object()))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    @DisplayName("JwtAuthInterceptor permite preflight OPTIONS sin token")
    void allowsOptionsPreflightWithoutToken() {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/api/groups/1/expenses");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isTrue();
    }

    @Test
    @DisplayName("JwtAuthInterceptor acepta JWT válido y guarda authenticatedUserId en el request")
    void acceptsValidJwtAndSetsUserIdAttribute() {
        User alice = new User("Alice", "alice@mail.com", "hash");
        ReflectionTestUtils.setField(alice, "id", 42L);
        String token = jwtService.generateToken(alice);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/groups/1/expenses");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertThat(allowed).isTrue();
        assertThat(request.getAttribute(JwtAuthInterceptor.AUTH_USER_ID_ATTR)).isEqualTo(42L);
    }

    @Test
    @DisplayName("GroupAuthorizationService lanza 404 si el grupo no existe")
    void requireMemberThrows404WhenGroupMissing() {
        when(groupRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> groupAuthorizationService.requireMember(99L, 1L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("GroupAuthorizationService lanza 403 si el usuario no es miembro del grupo")
    void requireMemberThrows403WhenUserNotMember() {
        when(groupRepository.existsById(10L)).thenReturn(true);
        when(groupMemberRepository.existsByGroupIdAndUserId(10L, 7L)).thenReturn(false);

        assertThatThrownBy(() -> groupAuthorizationService.requireMember(10L, 7L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    @DisplayName("GroupAuthorizationService permite el acceso si el usuario es miembro del grupo")
    void requireMemberAllowsGroupMember() {
        when(groupRepository.existsById(10L)).thenReturn(true);
        when(groupMemberRepository.existsByGroupIdAndUserId(10L, 1L)).thenReturn(true);

        assertThatCode(() -> groupAuthorizationService.requireMember(10L, 1L))
            .doesNotThrowAnyException();
    }
}
