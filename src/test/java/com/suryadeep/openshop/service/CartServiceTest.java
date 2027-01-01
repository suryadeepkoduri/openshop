package com.suryadeep.openshop.service;

import com.suryadeep.openshop.dto.request.CartItemRequest;
import com.suryadeep.openshop.dto.response.CartItemResponse;
import com.suryadeep.openshop.dto.response.CartResponse;
import com.suryadeep.openshop.entity.Cart;
import com.suryadeep.openshop.entity.CartItem;
import com.suryadeep.openshop.entity.User;
import com.suryadeep.openshop.entity.Product;
import com.suryadeep.openshop.entity.Variant;
import com.suryadeep.openshop.exception.ResourceNotFoundException;
import com.suryadeep.openshop.mapper.EntityMapper;
import com.suryadeep.openshop.repository.CartItemRepository;
import com.suryadeep.openshop.repository.CartRepository;
import com.suryadeep.openshop.repository.ProductRepository;
import com.suryadeep.openshop.repository.VariantRepository;
import com.suryadeep.openshop.service.implementation.CartServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private VariantRepository variantRepository;

    @Mock
    private EntityMapper entityMapper;

    @Mock
    private UserService userService;

    @Mock
    private CartItemRepository cartItemRepository;

    @InjectMocks
    private CartServiceImpl cartService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetCart() {
        User user = new User();
        Cart cart = new Cart();
        user.setCart(cart);

        when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
        when(entityMapper.toResponse(cart)).thenReturn(new CartResponse());

        CartResponse cartResponse = cartService.getCart();

        assertNotNull(cartResponse);
        verify(userService, times(1)).getCurrentAuthenticatedUser();
        verify(entityMapper, times(1)).toResponse(cart);
    }

    @Test
    void testAddItemToCart() {
        User user = new User();
        Cart cart = new Cart();
        user.setCart(cart);

        CartItemRequest cartItemRequest = new CartItemRequest();
        cartItemRequest.setVariantId(1L);
        cartItemRequest.setQuantity(2);

        Variant variant = new Variant();
        variant.setId(1L);

        when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
        when(variantRepository.findById(1L)).thenReturn(Optional.of(variant));
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(entityMapper.toCartItemResponse(any(CartItem.class))).thenReturn(new CartItemResponse());

        CartItemResponse cartItemResponse = cartService.addItemToCart(cartItemRequest);

        assertNotNull(cartItemResponse);
        verify(userService, times(1)).getCurrentAuthenticatedUser();
        verify(variantRepository, times(1)).findById(1L);
        verify(cartRepository, times(1)).save(any(Cart.class));
        verify(entityMapper, times(1)).toCartItemResponse(any(CartItem.class));
    }

    @Test
    void testAddItemToCartWithNonExistentVariant() {
        User user = new User();
        Cart cart = new Cart();
        user.setCart(cart);

        CartItemRequest cartItemRequest = new CartItemRequest();
        cartItemRequest.setVariantId(2L);
        cartItemRequest.setQuantity(3);

        when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
        when(variantRepository.findById(2L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () ->
                cartService.addItemToCart(cartItemRequest)
        );

        assertEquals("Variant with ID 2 not found", exception.getMessage());
        verify(userService, times(1)).getCurrentAuthenticatedUser();
        verify(variantRepository, times(1)).findById(2L);
        verifyNoInteractions(cartRepository, entityMapper);
    }

    @Test
    void testAddItemToCartWithCorrectQuantity() {
        User user = new User();
        Cart cart = new Cart();
        user.setCart(cart);

        CartItemRequest cartItemRequest = new CartItemRequest();
        cartItemRequest.setVariantId(3L);
        cartItemRequest.setQuantity(5);

        Variant variant = new Variant();
        variant.setId(3L);
        CartItem cartItem = new CartItem();
        cartItem.setQuantity(5);
        cartItem.setVariant(variant);

        when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
        when(variantRepository.findById(3L)).thenReturn(Optional.of(variant));
        when(cartItemRepository.save(any(CartItem.class))).thenReturn(cartItem);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(entityMapper.toCartItemResponse(cartItem)).thenReturn(new CartItemResponse());

        CartItemResponse cartItemResponse = cartService.addItemToCart(cartItemRequest);

        assertNotNull(cartItemResponse);
        assertEquals(5, cartItem.getQuantity());
        verify(userService, times(1)).getCurrentAuthenticatedUser();
        verify(variantRepository, times(1)).findById(3L);
        verify(cartRepository, times(1)).save(any(Cart.class));
        verify(entityMapper, times(1)).toCartItemResponse(cartItem);
    }

    @Test
    void testUpdateItemInCart() {
        User user = new User();
        Cart cart = new Cart();
        CartItem cartItem = new CartItem();
        cartItem.setId(1L);
        cartItem.setQuantity(1);
        cart.setCartItems(Collections.singletonList(cartItem));
        user.setCart(cart);

        CartItemRequest cartItemRequest = new CartItemRequest();
        cartItemRequest.setQuantity(2);

        when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(entityMapper.toCartItemResponse(any(CartItem.class))).thenReturn(new CartItemResponse());

        CartItemResponse cartItemResponse = cartService.updateItemInCart(cartItemRequest, 1L);

        assertNotNull(cartItemResponse);
        assertEquals(2, cartItem.getQuantity());
        verify(userService, times(1)).getCurrentAuthenticatedUser();
        verify(cartRepository, times(1)).save(any(Cart.class));
        verify(entityMapper, times(1)).toCartItemResponse(any(CartItem.class));
    }

    @Test
    void testRemoveItemFromCart() {
        User user = new User();
        Cart cart = new Cart();
        CartItem cartItem = new CartItem();
        cartItem.setId(1L);

        // Use a mutable ArrayList instead of singletonList
        cart.setCartItems(new ArrayList<>(Collections.singletonList(cartItem)));
        user.setCart(cart);

        when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);

        // Call the method to remove the item
        cartService.removeItemFromCart(1L);

        // Verify that the cart items list is empty after removal
        assertTrue(cart.getCartItems().isEmpty());
        verify(userService, times(1)).getCurrentAuthenticatedUser();
        verify(cartRepository, times(1)).save(any(Cart.class));
    }

    @Test
    void testAddItemRejectsDisabledProduct() {
        User user = new User();
        user.setCart(new Cart());
        Product product = new Product();
        product.setEnabled(false);
        Variant variant = new Variant();
        variant.setId(5L);
        variant.setProduct(product);

        CartItemRequest request = new CartItemRequest();
        request.setVariantId(5L);
        request.setQuantity(1);

        when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
        when(variantRepository.findById(5L)).thenReturn(Optional.of(variant));

        assertThrows(ResourceNotFoundException.class, () -> cartService.addItemToCart(request));
        verifyNoInteractions(cartItemRepository);
    }

    @Test
    void testAddExistingItemIncrementsQuantity() {
        User user = new User();
        Cart cart = new Cart();
        Variant variant = new Variant();
        variant.setId(1L);
        variant.setStock(10);
        CartItem existing = new CartItem();
        existing.setId(3L);
        existing.setVariant(variant);
        existing.setQuantity(2);
        cart.setCartItems(new ArrayList<>(Collections.singletonList(existing)));
        user.setCart(cart);

        CartItemRequest request = new CartItemRequest();
        request.setVariantId(1L);
        request.setQuantity(3);

        when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
        when(variantRepository.findById(1L)).thenReturn(Optional.of(variant));
        when(cartItemRepository.save(any(CartItem.class))).thenReturn(existing);
        when(entityMapper.toCartItemResponse(existing)).thenReturn(new CartItemResponse());

        cartService.addItemToCart(request);

        assertEquals(5, existing.getQuantity());
        verify(cartItemRepository, times(1)).save(existing);
        verify(cartRepository, never()).save(any(Cart.class));
    }

    @Test
    void testUpdateItemSavesChangesAndRejectsUnknownItem() {
        User user = new User();
        Cart cart = new Cart();
        Variant variant = new Variant();
        variant.setStock(4);
        CartItem item = new CartItem();
        item.setId(1L);
        item.setVariant(variant);
        item.setQuantity(1);
        cart.setCartItems(new ArrayList<>(Collections.singletonList(item)));
        user.setCart(cart);

        CartItemRequest request = new CartItemRequest();
        request.setQuantity(2);

        when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
        when(cartItemRepository.save(any(CartItem.class))).thenReturn(item);
        when(cartRepository.save(any(Cart.class))).thenReturn(cart);
        when(entityMapper.toCartItemResponse(any(CartItem.class))).thenReturn(new CartItemResponse());

        cartService.updateItemInCart(request, 1L);

        assertEquals(2, item.getQuantity());
        verify(cartItemRepository, times(1)).save(item);

        CartItemRequest tooHigh = new CartItemRequest();
        tooHigh.setQuantity(9);
        assertThrows(IllegalArgumentException.class, () -> cartService.updateItemInCart(tooHigh, 1L));
        assertThrows(ResourceNotFoundException.class, () -> cartService.updateItemInCart(request, 99L));
    }
}
