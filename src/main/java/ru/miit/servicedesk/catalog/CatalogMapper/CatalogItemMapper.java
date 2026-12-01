package ru.miit.servicedesk.catalog.mapper;

import ru.miit.servicedesk.catalog.dto.CatalogItemDto;
import ru.miit.servicedesk.catalog.entity.ServiceCatalogEntity;

public final class CatalogItemMapper {
    private CatalogItemMapper() {
    }

    public static CatalogItemDto toDto(ServiceCatalogEntity entity) {
        return new CatalogItemDto(entity.getId(), entity.getNameService(), entity.getDescription(),
                entity.getDeadline(), entity.isActive());
    }
}
