package com.suryadeep.openshop.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CartItemRequest {
    @NotNull(message = "Variant ID is required")
    private Long variantId;
    @Min(value = 1, message = "Quantity should be greater than 0")
    private int quantity;
}

