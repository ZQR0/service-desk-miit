package ru.miit.servicedesk.security.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import ru.miit.servicedesk.users.RoleEntity;
import ru.miit.servicedesk.users.UserEntity;
import ru.miit.servicedesk.users.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatabaseUserDetailsServiceTest {
    @Mock private UserRepository repository;
    private DatabaseUserDetailsService service;

    @BeforeEach
    void setUp() { service = new DatabaseUserDetailsService(repository); }

    @Test
    void loadUserByUsernameReturnsMappedUser() {
        RoleEntity role = new RoleEntity();
        role.setNameRole("DUTY_OFFICER");
        UserEntity user = new UserEntity();
        user.setId(17L);
        user.setLogin("dispatcher");
        user.setPasswordHash("encoded");
        user.setRole(role);
        when(repository.findByLoginIgnoreCase("dispatcher")).thenReturn(Optional.of(user));

        UserDetails result = service.loadUserByUsername("  dispatcher  ");

        assertThat(result.getUsername()).isEqualTo("dispatcher");
        assertThat(result.getPassword()).isEqualTo("encoded");
        assertThat(result.getAuthorities()).extracting("authority").containsExactly("ROLE_DUTY_OFFICER");
    }

    @Test
    void loadUserByUsernameThrowsSpringExceptionWhenUserIsMissing() {
        when(repository.findByLoginIgnoreCase("missing")).thenReturn(Optional.empty());
        assertThatExceptionOfType(UsernameNotFoundException.class)
            .isThrownBy(() -> service.loadUserByUsername("missing"))
            .withMessage("Invalid credentials");
    }
}
