package ru.miit.servicedesk.security;

import java.util.Optional;

public interface CurrentUser {
    Long id();
    String login();
    String role();
    Optional<Long> departmentId();
}
