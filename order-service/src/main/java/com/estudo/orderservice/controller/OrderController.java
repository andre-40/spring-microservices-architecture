package com.estudo.orderservice.controller;

import com.estudo.orderservice.dto.OrderPreview;
import com.estudo.orderservice.service.OrderService;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping
    public String getOrders() {
        return "Order Service funcionando!";
    }

    @GetMapping("/preview")
    public OrderPreview preview(@RequestParam @Positive long productId) {
        return service.preview(productId);
    }
}
