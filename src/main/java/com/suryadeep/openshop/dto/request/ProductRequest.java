package com.suryadeep.openshop.dto.request;


import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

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
    private List<MultipartFile> images;
    @Valid
    private List<VariantRequest> variants;

}

// name, description,category,variants