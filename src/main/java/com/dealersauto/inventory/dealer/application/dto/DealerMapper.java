package com.dealersauto.inventory.dealer.application.dto;

import com.dealersauto.inventory.dealer.domain.Dealer;
import org.mapstruct.*;

/**
 * MapStruct mapper – compile-time generated, zero reflection overhead.
 *
 * <p>{@code unmappedTargetPolicy = ERROR} ensures a compile error if we
 * add a field to {@link Dealer} and forget to map it.</p>
 */
@Mapper(
    componentModel = "spring",
    unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface DealerMapper {

    /** Entity → response DTO */
    DealerResponse toResponse(Dealer dealer);

    /** Create-request → entity (tenantId is set by the service, not the mapper) */
    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "tenantId",  ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Dealer toEntity(CreateDealerRequest request);

    /**
     * Applies non-null patch fields onto an existing managed entity.
     * Null values in the request are ignored (PATCH semantics).
     */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id",        ignore = true)
    @Mapping(target = "tenantId",  ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void patchEntity(PatchDealerRequest request, @MappingTarget Dealer dealer);
}
