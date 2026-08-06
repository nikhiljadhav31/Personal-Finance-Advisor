package com.financeadvisor.exception;

import com.financeadvisor.dto.request.CategoryRequest;
import com.financeadvisor.dto.response.ApiResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @SuppressWarnings("unused")
    void annotatedMethod(CategoryRequest request) {
        // target of the synthetic MethodParameter used to build a validation failure
    }

    @Test
    void resourceNotFoundIsMappedToNotFound() {
        ResponseEntity<ApiResponse<Object>> response =
                handler.handleResourceNotFound(new ResourceNotFoundException("Category not found"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getMessage()).isEqualTo("Category not found");
    }

    @Test
    void badRequestIsMappedToBadRequest() {
        ResponseEntity<ApiResponse<Object>> response =
                handler.handleBadRequest(new BadRequestException("Email is already registered"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Email is already registered");
    }

    @Test
    void unexpectedExceptionIsMappedToInternalServerError() {
        ResponseEntity<ApiResponse<Object>> response =
                handler.handleGeneralException(new IllegalStateException("boom"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Unexpected error: boom");
    }

    @Test
    void constraintViolationsAreJoinedIntoOneMessage() {
        CategoryRequest request = new CategoryRequest();
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            Set<ConstraintViolation<CategoryRequest>> violations = validator.validate(request);
            assertThat(violations).isNotEmpty();

            ResponseEntity<ApiResponse<Object>> response =
                    handler.handleConstraintViolation(new ConstraintViolationException(violations));

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getMessage()).contains("name");
        }
    }

    @Test
    void fieldErrorsAreJoinedIntoOneMessage() throws Exception {
        BindingResult bindingResult = new BeanPropertyBindingResult(new CategoryRequest(), "categoryRequest");
        bindingResult.rejectValue("name", "NotBlank", "must not be blank");
        bindingResult.rejectValue("icon", "Size", "size must be at most 50");
        MethodParameter methodParameter =
                new MethodParameter(getClass().getDeclaredMethod("annotatedMethod", CategoryRequest.class), 0);

        ResponseEntity<Object> response = handler.handleMethodArgumentNotValid(
                new MethodArgumentNotValidException(methodParameter, bindingResult), null, HttpStatus.BAD_REQUEST, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isInstanceOf(ApiResponse.class);
        ApiResponse<?> body = (ApiResponse<?>) response.getBody();
        assertThat(body.getMessage()).isEqualTo("name: must not be blank; icon: size must be at most 50");
    }
}
