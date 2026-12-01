package ru.miit.servicedesk.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RoleNameTest {

    @ParameterizedTest
    @EnumSource(RoleName.class)
    void parsesEverySupportedDatabaseRole(RoleName role) {
        assertThat(RoleName.fromDatabase(role.name())).isEqualTo(role);
    }

    @Test
    void rejectsUnknownDatabaseRoleWithReadableError() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> RoleName.fromDatabase("SUPERUSER"))
                .withMessage("Unsupported role: SUPERUSER");
    }
}
