package com.estudo.orderservice.mapper;

import com.estudo.orderservice.dto.OrderPreview;
import com.estudo.orderservice.dto.ProductResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderMapper {
    @Mapping(source = "id", target = "productId")
    @Mapping(source = "name", target = "productName")
    @Mapping(source = "price", target = "unitPrice")
    OrderPreview toPreview(ProductResponse product);
}
