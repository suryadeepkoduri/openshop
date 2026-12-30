package com.suryadeep.openshop.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OrderRequest {
    @NotNull(message = "Shipping address ID is required")
    private Long shippingAddressId;

    @NotBlank(message = "Payment method is required")
    @Pattern(regexp = "CASH_ON_DELIVERY|CARD|UPI", message = "Unsupported payment method")
    private String paymentMethod;

    @Size(max = 1000, message = "Order notes must be at most 1000 characters")
    private String orderNotes;
}
