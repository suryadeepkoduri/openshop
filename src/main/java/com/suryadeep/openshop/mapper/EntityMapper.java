package com.suryadeep.openshop.mapper;


import com.suryadeep.openshop.dto.request.*;
import com.suryadeep.openshop.dto.response.*;
import com.suryadeep.openshop.entity.*;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring")
public interface EntityMapper {

    // ===================== Product =====================
    @Mapping(target = "category.id", source = "categoryId")
    @Mapping(target = "images", ignore = true) // handled manually
    @Mapping(target = "enabled", ignore = true) // handled explicitly in service
    Product toProductEntity(ProductRequest request);

    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "imageUrls", expression = "java(product.getImages() == null ? java.util.List.of() : product.getImages().stream().map(image -> image.getImageUrl()).toList())")
    ProductResponse toProductResponse(Product product);

    List<ProductResponse> toProductResponseList(List<Product> products);

    // ===================== Variant =====================
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "stock", source = "stockQuantity")
    Variant toVariantEntity(VariantRequest request);

    @Mapping(target = "stockQuantity", source = "stock")
    VariantResponse toVariantResponse(Variant variant);

    List<VariantResponse> toVariantResponseList(List<Variant> variants);

    // ===================== Category =====================
    @Mapping(target = "images",ignore = true)
    Category toCategoryEntity(CategoryRequest request);

    CategoryResponse toCategoryResponse(Category category);

    List<CategoryResponse> toCategoryResponseList(List<Category> categories);

    // ===================== Address =====================
    Address toAddressEntity(AddressRequest request);
    AddressResponse toAddressResponse(Address address);
    List<AddressResponse> toAddressResponseList(List<Address> addresses);

    // ===================== User =====================
    @Mapping(target = "name",source = "username")
    User toUserEntity(UserRegisterRequest request);
    @Mapping(target = "username",source = "name")
    @Mapping(target = "userId", source = "id")
    @Mapping(target = "roles", expression = "java(user.getRoles() == null ? java.util.List.of() : user.getRoles().stream().map(role -> role.getRoleName()).toList())")
    UserResponse toUserResponse(User user);

    @Mapping(target = "variant.id", source = "variantId")
    @Mapping(target = "cart", ignore = true)
    @Mapping(target = "price", ignore = true)
    CartItem toCartItemEntity(CartItemRequest cartItemRequest);

    @Mapping(target = "variantId", source = "variant.id")
    @Mapping(target = "quantity", source = "quantity")
    @Mapping(target = "productId", source = "variant.product.id")
    @Mapping(target = "productName", source = "variant.product.name")
    @Mapping(target = "variantName", source = "variant.name")
    @Mapping(target = "imageUrl", expression = "java(cartItem.getVariant() == null || cartItem.getVariant().getProduct() == null || cartItem.getVariant().getProduct().getImages() == null || cartItem.getVariant().getProduct().getImages().isEmpty() ? null : cartItem.getVariant().getProduct().getImages().get(0).getImageUrl())")
    @Mapping(target = "unitPrice", source = "variant.price")
    @Mapping(target = "lineTotal", expression = "java(cartItem.getVariant() == null || cartItem.getVariant().getPrice() == null ? null : cartItem.getVariant().getPrice().multiply(java.math.BigDecimal.valueOf(cartItem.getQuantity())))")
    CartItemResponse toCartItemResponse(CartItem cartItem);

    @Mapping(target = "cartItems", source = "cartItems")
    @Mapping(target = "price", expression = "java(cart.getCartItems() == null ? java.math.BigDecimal.ZERO : cart.getCartItems().stream().filter(ci -> ci.getVariant() != null && ci.getVariant().getPrice() != null).map(ci -> ci.getVariant().getPrice().multiply(java.math.BigDecimal.valueOf(ci.getQuantity()))).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add))")
    CartResponse toResponse(Cart cart);

    List<CartResponse> toResponseList(List<Cart> carts);

    default List<CartItemResponse> toCartItemResponseList(List<CartItem> cartItems) {
        return cartItems == null ? List.of() : cartItems.stream().map(this::toCartItemResponse).toList();
    }

}