package com.suryadeep.openshop.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class ProductRequest {
    @NotBlank
    private String name;
    private String description;
    private Boolean enabled;
    @NotNull(message = "Category ID is required")
    private Long categoryId;
    @Size(max = 10, message = "A product can have at most 10 images")
    private List<String> imageUrls;
    @Valid
    private List<VariantRequest> variants;
}
