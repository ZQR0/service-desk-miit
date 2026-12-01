package ru.miit.servicedesk.catalog.dto;

public record CatalogItemDto(Long id, String name, String description, Integer deadlineHours, boolean active) {
}
