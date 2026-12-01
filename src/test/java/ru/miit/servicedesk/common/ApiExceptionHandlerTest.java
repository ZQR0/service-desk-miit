package ru.miit.servicedesk.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void mapsNotFoundToStable404Payload() {
        ResponseEntity<ApiError> response = handler.handleNotFound(new NotFoundException("User not found"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("ENTITY_NOT_FOUND");
        assertThat(response.getBody().message()).isEqualTo("User not found");
        assertThat(response.getBody().fieldErrors()).isEqualTo(Map.of());
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void preservesConflictCode() {
        ResponseEntity<ApiError> response = handler.handleConflict(
                new ConflictException("LOGIN_ALREADY_EXISTS", "Login is already occupied"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("LOGIN_ALREADY_EXISTS");
    }

    @Test
    void mapsInvalidRequestToBadRequest() {
        ResponseEntity<ApiError> response = handler.handleInvalidRequest(
                new InvalidRequestException("INVALID_PAGE", "Page size must be between 1 and 100"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("INVALID_PAGE");
    }

    @Test
    void mapsAccessDeniedWithoutLeakingOriginalMessage() {
        ResponseEntity<ApiError> response = handler.handleAccessDenied(
                new AccessDeniedException("internal authorization expression"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("ACCESS_DENIED");
        assertThat(response.getBody().message()).isEqualTo("Access is denied");
    }

    @Test
    void mapsUnexpectedExceptionToGenericMessage() {
        ResponseEntity<ApiError> response = handler.handleUnexpected(
                new IllegalStateException("jdbc:postgresql://secret-host/private"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_ERROR");
        assertThat(response.getBody().message()).isEqualTo("An unexpected error occurred");
        assertThat(response.getBody().toString()).doesNotContain("secret-host");
    }
}
