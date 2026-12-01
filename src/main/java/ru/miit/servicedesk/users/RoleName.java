package ru.miit.servicedesk.users;

public enum RoleName {
    TEACHER(true),
    DEPARTMENT_HEAD(true),
    DEPARTMENT_STAFF(true),
    DUTY_OFFICER(false),
    ADMIN(false);

    private final boolean departmentRequired;

    RoleName(boolean departmentRequired) {
        this.departmentRequired = departmentRequired;
    }

    public boolean isDepartmentRequired() {
        return departmentRequired;
    }

    public static RoleName fromDatabase(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Role name cannot be null");
        }
        try {
            return valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unsupported role: " + value, exception);
        }
    }
}
