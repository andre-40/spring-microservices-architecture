package com.estudo.productservice.dto;

import java.math.BigDecimal;

public record ProductResponse(Long id, String sku, String name, BigDecimal price) {}
