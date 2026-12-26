package com.estudo.orderservice.service;

import com.estudo.orderservice.client.ProductClient;
import com.estudo.orderservice.dto.OrderPreview;
import com.estudo.orderservice.mapper.OrderMapper;
import org.springframework.stereotype.Service;

@Service
public class OrderService {
    private final ProductClient productClient;
    private final OrderMapper mapper;

    public OrderService(ProductClient productClient, OrderMapper mapper) {
        this.productClient = productClient;
        this.mapper = mapper;
    }

    public OrderPreview preview(long productId) {
        return mapper.toPreview(productClient.findById(productId));
    }
}
