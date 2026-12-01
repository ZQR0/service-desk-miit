package ru.miit.servicedesk.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AuthenticatedUserTest {

    @Test
    void exposesDatabaseIdentityAndPrefixedAuthority() {
        AuthenticatedUser user = new AuthenticatedUser(
                7L, "teacher", "hash", "TEACHER", 3L
        );

        assertThat(user.id()).isEqualTo(7L);
        assertThat(user.departmentId()).isEqualTo(3L);
        assertThat(user.getUsername()).isEqualTo("teacher");
        assertThat(user.getPassword()).isEqualTo("hash");
        assertThat(user.getAuthorities()).extracting("authority").containsExactly("ROLE_TEACHER");
        assertThat(user.isEnabled()).isTrue();
    }
}
