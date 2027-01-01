package com.suryadeep.openshop.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AddressRequest {
    @NotBlank(message = "Address line is required")
    @Size(max = 255)
    String addressLine;
    @NotBlank(message = "City is required")
    @Size(max = 100)
    String city;
    @NotBlank(message = "State is required")
    @Size(max = 100)
    String state;
    @NotBlank(message = "Country is required")
    @Size(max = 100)
    String country;
    @NotBlank(message = "Pincode is required")
    @Size(max = 20)
    String pincode;
}
