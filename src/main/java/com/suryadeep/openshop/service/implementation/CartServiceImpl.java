package com.suryadeep.openshop.service.implementation;

import com.suryadeep.openshop.dto.request.CartItemRequest;
import com.suryadeep.openshop.dto.response.CartItemResponse;
import com.suryadeep.openshop.dto.response.CartResponse;
import com.suryadeep.openshop.entity.Cart;
import com.suryadeep.openshop.entity.CartItem;
import com.suryadeep.openshop.entity.User;
import com.suryadeep.openshop.entity.Variant;
import com.suryadeep.openshop.exception.ResourceNotFoundException;
import com.suryadeep.openshop.mapper.EntityMapper;
import com.suryadeep.openshop.repository.CartItemRepository;
import com.suryadeep.openshop.repository.CartRepository;
import com.suryadeep.openshop.repository.VariantRepository;
import com.suryadeep.openshop.service.CartService;
import com.suryadeep.openshop.service.UserService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;

@Slf4j
@AllArgsConstructor
@Service
@Transactional
public class CartServiceImpl implements CartService {
    
    private final UserService userService;
    private final EntityMapper entityMapper;
    private final VariantRepository variantRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;

    @Override
    @Transactional(readOnly = true)
    public CartResponse getCart() {
        User user = userService.getCurrentAuthenticatedUser();
        Cart cart = user.getCart();
        log.info("Fetching cart for user with ID: {}", user.getId());
        if (cart == null) {
            CartResponse response = new CartResponse();
            response.setCartItems(new ArrayList<>());
            response.setPrice(BigDecimal.ZERO);
            return response;
        }
        return entityMapper.toResponse(cart);
    }

    @Override
    public CartItemResponse addItemToCart(CartItemRequest cartItemRequest) {
        validateQuantity(cartItemRequest.getQuantity());

        User user = userService.getCurrentAuthenticatedUser();
        Cart cart = getOrCreateCart(user);
        log.info("Adding item to cart for user with ID: {}", user.getId());

        Variant variant = variantRepository.findById(cartItemRequest.getVariantId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Variant with ID %s not found", cartItemRequest.getVariantId())));
        validateAvailable(variant);

        if (cart.getCartItems() != null && !cart.getCartItems().isEmpty()) {
            Optional<CartItem> existingCartItem = cart.getCartItems().stream()
                    .filter(item -> item.getVariant() != null
                            && item.getVariant().getId() != null
                            && item.getVariant().getId().equals(cartItemRequest.getVariantId()))
                    .findFirst();

            if (existingCartItem.isPresent()) {
                CartItem cartItem = existingCartItem.get();
                long combinedQuantity = (long) cartItem.getQuantity() + cartItemRequest.getQuantity();
                if (combinedQuantity > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException("Quantity is too large");
                }
                int newQuantity = (int) combinedQuantity;
                validateStock(variant, newQuantity);
                cartItem.setQuantity(newQuantity);
                cartItemRepository.save(cartItem);
                log.info("Updated quantity for existing cart item with ID: {}", cartItem.getId());
                return entityMapper.toCartItemResponse(cartItem);
            }
        }

        validateStock(variant, cartItemRequest.getQuantity());
        CartItem newCartItem = new CartItem();
        newCartItem.setCart(cart);
        newCartItem.setQuantity(cartItemRequest.getQuantity());
        newCartItem.setVariant(variant);
        CartItem savedCartItem = cartItemRepository.save(newCartItem);
        cart.getCartItems().add(savedCartItem);
        cartRepository.save(cart);
        log.info("Added new cart item with ID: {}", savedCartItem.getId());

        return entityMapper.toCartItemResponse(savedCartItem);
    }

    @Override
    public void removeItemFromCart(Long cartItemId) {
        User user = userService.getCurrentAuthenticatedUser();
        Cart cart = user.getCart();
        log.info("Removing item from cart for user with ID: {}", user.getId());

        if (cart == null) {
            throw new ResourceNotFoundException("Cart item with ID " + cartItemId + " not found");
        }

        if (cart.getCartItems() == null || cart.getCartItems().isEmpty()) {
            log.warn("Cart is empty. Cannot remove item from cart.");
            throw new IllegalStateException("Cart is empty. Cannot remove item from cart.");
        }

        boolean removed = cart.getCartItems().removeIf(
                item -> item.getId() != null && item.getId().equals(cartItemId));
        if (!removed) {
            throw new ResourceNotFoundException("Cart item with ID " + cartItemId + " not found");
        }
        cartRepository.save(cart);
        log.info("Removed cart item with ID: {}", cartItemId);
    }

    @Override
    public CartItemResponse updateItemInCart(CartItemRequest cartItemRequest, Long cartItemId) {
        validateQuantity(cartItemRequest.getQuantity());

        User user = userService.getCurrentAuthenticatedUser();
        Cart cart = user.getCart();
        log.info("Updating item in cart for user with ID: {}", user.getId());

        if (cart == null || cart.getCartItems() == null) {
            throw new ResourceNotFoundException("Cart item not found");
        }
        CartItem cartItem = cart.getCartItems().stream()
                .filter(item -> item.getId() != null && item.getId().equals(cartItemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));

        validateStock(cartItem.getVariant(), cartItemRequest.getQuantity());
        cartItem.setQuantity(cartItemRequest.getQuantity());
        cartItemRepository.save(cartItem);
        cartRepository.save(cart);
        log.info("Updated cart item with ID: {}", cartItemId);

        return entityMapper.toCartItemResponse(cartItem);
    }

    private Cart getOrCreateCart(User user) {
        Cart cart = user.getCart();
        if (cart == null) {
            cart = new Cart();
            user.setCart(cart);
            cart = cartRepository.save(cart);
            log.info("Initialized cart for user with ID: {}", user.getId());
        }
        return cart;
    }

    private void validateAvailable(Variant variant) {
        if (variant.getProduct() != null && !variant.getProduct().isEnabled()) {
            throw new ResourceNotFoundException(
                    String.format("Variant with ID %s is not available", variant.getId()));
        }
    }

    private void validateQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
    }

    private void validateStock(Variant variant, int requestedQuantity) {
        if (variant != null && variant.getStock() != null && requestedQuantity > variant.getStock()) {
            throw new IllegalArgumentException(
                    String.format("Requested quantity %d exceeds available stock %d",
                            requestedQuantity, variant.getStock()));
        }
    }
}
