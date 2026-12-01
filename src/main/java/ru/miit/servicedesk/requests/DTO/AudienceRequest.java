package ru.miit.servicedesk.requests.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record AudienceRequest(@NotBlank @Size(max = 20) String number) {}
