package com.suryadeep.openshop.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class VariantRequest {
    private Long id;

    @NotBlank(message = "Variant name is required")
    private String name;

    @NotNull(message = "Variant price is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Variant price must not be negative")
    private BigDecimal price;

    @Min(value = 0, message = "Stock quantity must not be negative")
    private int stockQuantity;
}

