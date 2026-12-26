package com.estudo.orderservice.controller;

import com.estudo.orderservice.dto.OrderPreview;
import com.estudo.orderservice.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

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
    public OrderPreview preview(@RequestParam long productId) {
        if (productId < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product id must be positive");
        }
        return service.preview(productId);
    }
}
