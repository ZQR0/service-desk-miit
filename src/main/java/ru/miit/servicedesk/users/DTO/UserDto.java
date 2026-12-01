package ru.miit.servicedesk.users.dto;

public record UserDto(Long id, String login, String name, String lastName, String patronymic,
        Short roleId, String role, Long departmentId, String department) {
}
