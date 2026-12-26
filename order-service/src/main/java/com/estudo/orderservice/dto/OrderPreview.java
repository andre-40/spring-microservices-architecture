package com.estudo.orderservice.dto;

import java.math.BigDecimal;

public record OrderPreview(long productId, String productName, BigDecimal unitPrice) {}
