package ru.miit.servicedesk.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ru.miit.servicedesk.requests.dto.CreateRequestRequest;
import ru.miit.servicedesk.users.dto.UserSummaryDto;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DtoValidationTest {
    private static jakarta.validation.ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() { factory.close(); }

    @Test
    void userSummaryDtoRequiresOnlyId() {
        assertThat(paths(validator.validate(new UserSummaryDto(null, null))))
            .containsExactly("id");
    }

    @Test
    void createRequestRequestValidatesRequiredIdsAndDescriptionLength() {
        CreateRequestRequest request = new CreateRequestRequest(null, null, "x".repeat(4001));

        assertThat(paths(validator.validate(request)))
            .containsExactlyInAnyOrder("audienceId", "serviceId", "description");
    }

    private static Set<String> paths(Set<? extends ConstraintViolation<?>> violations) {
        return violations.stream().map(v -> v.getPropertyPath().toString()).collect(java.util.stream.Collectors.toSet());
    }
}
