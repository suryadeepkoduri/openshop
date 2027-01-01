    package com.suryadeep.openshop.service;

    import com.suryadeep.openshop.dto.request.OrderRequest;
    import com.suryadeep.openshop.dto.response.OrderResponse;
    import com.suryadeep.openshop.entity.*;
    import com.suryadeep.openshop.entity.enums.OrderStatus;
    import com.suryadeep.openshop.exception.ResourceNotFoundException;
    import com.suryadeep.openshop.mapper.OrderMapper;
    import com.suryadeep.openshop.repository.AddressRepository;
    import com.suryadeep.openshop.repository.CartRepository;
    import com.suryadeep.openshop.repository.OrderRepository;
    import com.suryadeep.openshop.repository.VariantRepository;
    import com.suryadeep.openshop.service.implementation.OrderServiceImpl;
    import org.junit.jupiter.api.BeforeEach;
    import org.junit.jupiter.api.Test;
    import org.mockito.InjectMocks;
    import org.mockito.Mock;
    import org.mockito.MockitoAnnotations;

    import java.math.BigDecimal;
    import java.util.Collections;
    import java.util.List;
    import java.util.Optional;

    import static org.junit.jupiter.api.Assertions.*;
    import static org.mockito.ArgumentMatchers.any;
    import static org.mockito.Mockito.*;

    class OrderServiceTest {

        @Mock
        private UserService userService;

        @Mock
        private CartRepository cartRepository;

        @Mock
        private OrderRepository orderRepository;

        @Mock
        private VariantRepository variantRepository;

        @Mock
        private OrderMapper orderMapper;

        @Mock
        private AddressRepository addressRepository;

        @InjectMocks
        private OrderServiceImpl orderService;

        @BeforeEach
        void setUp() {
            MockitoAnnotations.openMocks(this);
        }

        @Test
        void testCreateOrder() {
            // Set up user and cart
            User user = new User();
            Cart cart = new Cart();

            // Create and set a valid variant for the cart item
            Variant variant = new Variant();
            variant.setPrice(BigDecimal.valueOf(500)); // Set price for the variant

            CartItem cartItem = new CartItem();
            cartItem.setVariant(variant); // Ensure the variant is not null
            cartItem.setQuantity(1); // Set quantity for the cart item

            cart.setCartItems(new java.util.ArrayList<>(Collections.singletonList(cartItem))); // Add cart item to cart
            user.setCart(cart); // Assign the cart to the user

            OrderRequest orderRequest = new OrderRequest();
            orderRequest.setShippingAddressId(1L);
            orderRequest.setPaymentMethod("Credit Card");
            orderRequest.setOrderNotes("Please deliver between 5-6 PM");

            Address address = new Address();
            address.setId(1L);
            user.setAddresses(new java.util.ArrayList<>(java.util.List.of(address)));
            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
            when(orderRepository.save(any(Order.class))).thenReturn(new Order());
            when(orderMapper.toResponse(any(Order.class))).thenReturn(new OrderResponse());

            OrderResponse response = orderService.createOrder(orderRequest);

            assertNotNull(response);
            verify(cartRepository, times(1)).save(cart);
        }

        @Test
        void testCreateOrderWithInvalidShippingAddress() {
            User user = new User();
            Cart cart = new Cart();

            CartItem cartItem = new CartItem();
            Variant variant = new Variant();
            variant.setPrice(BigDecimal.valueOf(400));
            cartItem.setVariant(variant);
            cartItem.setQuantity(1);

            cart.setCartItems(Collections.singletonList(cartItem));
            user.setCart(cart);

            OrderRequest orderRequest = new OrderRequest();
            orderRequest.setShippingAddressId(999L); // Invalid ID

            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);

            assertThrows(ResourceNotFoundException.class, () -> orderService.createOrder(orderRequest));
            verify(userService, times(1)).getCurrentAuthenticatedUser();
        }

        @Test
        void testCreateOrderWithEmptyCart() {
            User user = new User();
            Cart cart = new Cart();

            cart.setCartItems(Collections.emptyList());
            user.setCart(cart);

            OrderRequest orderRequest = new OrderRequest();

            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);

            assertThrows(IllegalStateException.class, () -> orderService.createOrder(orderRequest));
            verify(userService, times(1)).getCurrentAuthenticatedUser();
        }

        @Test
        void testCreateOrderWithNullCartVariant() {
            User user = new User();
            Cart cart = new Cart();

            CartItem cartItem = new CartItem();
            cartItem.setVariant(null); // Null variant
            cartItem.setQuantity(1);

            cart.setCartItems(Collections.singletonList(cartItem));
            user.setCart(cart);

            Address address = new Address();
            address.setId(1L);
            user.setAddresses(new java.util.ArrayList<>(java.util.List.of(address)));
            OrderRequest orderRequest = new OrderRequest();
            orderRequest.setShippingAddressId(1L);

            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);

            assertThrows(IllegalStateException.class, () -> orderService.createOrder(orderRequest));
            verify(userService, times(1)).getCurrentAuthenticatedUser();
        }

        @Test
        void testCreateOrderWithNoCartAssignedToUser() {
            User user = new User();
            user.setCart(null); // No cart assigned

            OrderRequest orderRequest = new OrderRequest();

            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);

            assertThrows(IllegalStateException.class, () -> orderService.createOrder(orderRequest));
            verify(userService, times(1)).getCurrentAuthenticatedUser();
        }

        @Test
        void testGetOrder() {
            User user = new User();
            user.setId(1L);
            Order order = new Order();
            order.setUser(user);
            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
            when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
            when(orderMapper.toResponse(order)).thenReturn(new OrderResponse());

            OrderResponse response = orderService.getOrder(1L);

            assertNotNull(response);
        }

        @Test
        void testGetOrderAccessDeniedForOtherUser() {
            User owner = new User();
            owner.setId(1L);
            User otherUser = new User();
            otherUser.setId(2L);
            Order order = new Order();
            order.setUser(owner);
            when(userService.getCurrentAuthenticatedUser()).thenReturn(otherUser);
            when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

            assertThrows(org.springframework.security.access.AccessDeniedException.class,
                    () -> orderService.getOrder(1L));
        }

        @Test
        void testCancelOrder() {
            Order order = new Order();
            User user = new User();
            user.setId(1L);
            order.setUser(user);
            order.setStatus(OrderStatus.PENDING);
            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
            when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

            String result = orderService.cancelOrder(1L);

            assertEquals("Order canceled successfully!", result);
            assertEquals(OrderStatus.CANCELLED, order.getStatus());
        }

        @Test
        void testGetUserOrders() {
            User user = new User();
            user.setId(1L);
            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
            when(orderRepository.findByUserId(1L)).thenReturn(Collections.singletonList(new Order()));
            when(orderMapper.toResponse(any(Order.class))).thenReturn(new OrderResponse());

            List<OrderResponse> responses = orderService.getUserOrders();

            assertFalse(responses.isEmpty());
        }

        @Test
        void testDownloadInvoice() throws Exception {
            User user = new User();
            user.setId(1L);
            Order order = new Order();
            order.setUser(user);
            order.setOrderNumber("ORD-12345");
            order.setTotalPrice(BigDecimal.valueOf(1000));
            order.setCurrencyCode("INR");
            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
            when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

            byte[] invoice = orderService.downloadInvoice(1L);

            assertNotNull(invoice);
            assertTrue(invoice.length > 4);
            assertEquals("%PDF", new String(invoice, 0, 4));
            try (org.apache.pdfbox.pdmodel.PDDocument pdf =
                         org.apache.pdfbox.Loader.loadPDF(invoice)) {
                String text = new org.apache.pdfbox.text.PDFTextStripper().getText(pdf);
                assertTrue(text.contains("ORD-12345"));
                assertTrue(text.contains("INR 1000.00"));
            }
        }
    
        @Test
        void testCreateOrderDecrementsStockAndRejectsInsufficientStock() {
            User user = new User();
            Cart cart = new Cart();
            Variant variant = new Variant();
            variant.setId(5L);
            variant.setName("Large");
            variant.setPrice(BigDecimal.valueOf(100));
            variant.setStock(2);
            CartItem cartItem = new CartItem();
            cartItem.setVariant(variant);
            cartItem.setQuantity(1);
            cart.setCartItems(new java.util.ArrayList<>(java.util.List.of(cartItem)));
            user.setCart(cart);
            Address address = new Address();
            address.setId(1L);
            user.setAddresses(new java.util.ArrayList<>(java.util.List.of(address)));
            OrderRequest orderRequest = new OrderRequest();
            orderRequest.setShippingAddressId(1L);
            orderRequest.setPaymentMethod("CARD");
            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
            when(variantRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(variant));
            when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
            when(orderMapper.toResponse(any(Order.class))).thenReturn(new OrderResponse());

            orderService.createOrder(orderRequest);

            assertEquals(1, variant.getStock());
            verify(variantRepository, times(1)).save(variant);

            CartItem tooMany = new CartItem();
            tooMany.setVariant(variant);
            tooMany.setQuantity(5);
            cart.setCartItems(new java.util.ArrayList<>(java.util.List.of(tooMany)));
            assertThrows(IllegalStateException.class, () -> orderService.createOrder(orderRequest));
        }

        @Test
        void testUpdateOrderStatusRejectsInvalidTransition() {
            Order order = new Order();
            order.setStatus(OrderStatus.SHIPPED);
            when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

            assertThrows(IllegalStateException.class,
                    () -> orderService.updateOrderStatus(1L, OrderStatus.PENDING));
        }

        @Test
        void testCancelOrderRestoresStock() {
            User user = new User();
            user.setId(1L);
            Variant variant = new Variant();
            variant.setStock(4);
            OrderItem item = new OrderItem();
            item.setVariant(variant);
            item.setQuantity(2);
            Order order = new Order();
            order.setUser(user);
            order.setStatus(OrderStatus.CONFIRMED);
            order.setOrderItems(List.of(item));
            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);
            when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

            orderService.cancelOrder(1L);

            assertEquals(6, variant.getStock());
            verify(variantRepository, times(1)).save(variant);
        }

        @Test
        void testVerifyPaymentMatchesOrderReference() {
            Order order = new Order();
            order.setPaymentRefNo("txnORD-123");
            order.setPaymentStatus(com.suryadeep.openshop.entity.enums.PaymentStatus.PENDING);
            when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

            org.junit.jupiter.api.Assertions.assertTrue(orderService.verifyPayment(1L, "txnORD-123"));
            org.junit.jupiter.api.Assertions.assertEquals(
                    com.suryadeep.openshop.entity.enums.PaymentStatus.PAID, order.getPaymentStatus());
            org.junit.jupiter.api.Assertions.assertFalse(orderService.verifyPayment(1L, "txnWRONG"));
        }

        @Test
        void testVerifyPaymentRejectsCancelledOrder() {
            Order order = new Order();
            order.setStatus(OrderStatus.CANCELLED);
            order.setPaymentRefNo("txn123");
            when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

            assertThrows(IllegalStateException.class, () -> orderService.verifyPayment(1L, "txn123"));
            verify(orderRepository, never()).save(order);
        }

        @Test
        void testCreateOrderRejectsNonPositiveQuantity() {
            User user = new User();
            Cart cart = new Cart();
            Variant variant = new Variant();
            variant.setPrice(BigDecimal.TEN);
            CartItem item = new CartItem();
            item.setVariant(variant);
            item.setQuantity(0);
            cart.setCartItems(new java.util.ArrayList<>(java.util.List.of(item)));
            user.setCart(cart);
            Address address = new Address();
            address.setId(1L);
            user.setAddresses(new java.util.ArrayList<>(java.util.List.of(address)));
            OrderRequest orderRequest = new OrderRequest();
            orderRequest.setShippingAddressId(1L);
            orderRequest.setPaymentMethod("CARD");
            when(userService.getCurrentAuthenticatedUser()).thenReturn(user);

            assertThrows(IllegalStateException.class, () -> orderService.createOrder(orderRequest));
        }
}
