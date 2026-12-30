package com.suryadeep.openshop.dto.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartItemResponse {
    Long id;
    Long variantId;
    Long quantity;
    Long productId;
    String productName;
    String variantName;
    String imageUrl;
    BigDecimal unitPrice;
    BigDecimal lineTotal;
}
