package com.estudo.productservice.mapper;

import com.estudo.productservice.domain.Product;
import com.estudo.productservice.dto.ProductResponse;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductMapper {
    ProductResponse toResponse(Product product);
}
