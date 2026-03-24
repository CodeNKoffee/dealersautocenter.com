package com.dealersauto.inventory.vehicle.application.dto;

import com.dealersauto.inventory.vehicle.domain.Vehicle;
import org.mapstruct.*;

/**
 * MapStruct mapper for {@link Vehicle}.
 *
 * <p>The {@code dealerId} and {@code dealerName} in {@link VehicleResponse} are
 * extracted from the nested {@code dealer} relationship via dot-notation
 * source paths.</p>
 */
@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface VehicleMapper {

    @Mapping(source = "dealer.id",   target = "dealerId")
    @Mapping(source = "dealer.name", target = "dealerName")
    VehicleResponse toResponse(Vehicle vehicle);

    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "tenantId",  ignore = true)
    @Mapping(target = "dealer",    ignore = true)   // service resolves dealer entity
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Vehicle toEntity(CreateVehicleRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "tenantId",  ignore = true)
    @Mapping(target = "dealer",    ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void patchEntity(PatchVehicleRequest request, @MappingTarget Vehicle vehicle);
}
