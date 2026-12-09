package com.tomas.backend.exception;

import com.tomas.backend.dto.ApiErrorResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("handleResponseStatus preserva el status HTTP y el mensaje")
    void handleResponseStatusPreservesStatusAndMessage() {
        ResponseStatusException ex = new ResponseStatusException(
            HttpStatus.FORBIDDEN,
            "No tenés permiso para acceder a este grupo"
        );

        ResponseEntity<ApiErrorResponse> response = handler.handleResponseStatus(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(403);
        assertThat(response.getBody().message()).isEqualTo("No tenés permiso para acceder a este grupo");
    }

    @Test
    @DisplayName("handleValidation devuelve 400 con fieldErrors y resumen legible")
    void handleValidationReturnsFieldErrorsAndSummary() throws NoSuchMethodException {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "El formato del email no es válido"));
        bindingResult.addError(new FieldError("request", "password", "La contraseña debe tener al menos 6 caracteres"));

        Method dummyMethod = GlobalExceptionHandlerTest.class.getDeclaredMethod("dummyTarget", String.class);
        MethodParameter parameter = new MethodParameter(dummyMethod, 0);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

        ResponseEntity<ApiErrorResponse> response = handler.handleValidation(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().fieldErrors())
            .containsEntry("email", "El formato del email no es válido")
            .containsEntry("password", "La contraseña debe tener al menos 6 caracteres");
        assertThat(response.getBody().message())
            .contains("El formato del email no es válido")
            .contains("La contraseña debe tener al menos 6 caracteres");
    }

    @Test
    @DisplayName("handleDataIntegrity devuelve 409 Conflict sin exponer detalles SQL")
    void handleDataIntegrityReturns409WithoutSqlDetails() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
            "ERROR: duplicate key value violates unique constraint uk_users_email"
        );

        ResponseEntity<ApiErrorResponse> response = handler.handleDataIntegrity(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).doesNotContain("uk_users_email");
    }

    @Test
    @DisplayName("handleUnexpected devuelve 500 con mensaje genérico sin filtrar detalles internos")
    void handleUnexpectedReturnsGeneric500() {
        RuntimeException ex = new RuntimeException("NullPointerException en tabla secreta");

        ResponseEntity<ApiErrorResponse> response = handler.handleUnexpected(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message())
            .isEqualTo("Error interno del servidor")
            .doesNotContain("tabla secreta");
    }

    @SuppressWarnings("unused")
    private void dummyTarget(String input) {}
}
