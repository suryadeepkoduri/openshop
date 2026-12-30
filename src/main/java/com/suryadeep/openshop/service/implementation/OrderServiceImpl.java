package com.suryadeep.openshop.service.implementation;

import com.suryadeep.openshop.dto.request.OrderRequest;
import com.suryadeep.openshop.dto.response.OrderResponse;
import com.suryadeep.openshop.entity.*;
import com.suryadeep.openshop.entity.enums.OrderStatus;
import com.suryadeep.openshop.entity.enums.PaymentStatus;
import com.suryadeep.openshop.exception.ResourceNotFoundException;
import com.suryadeep.openshop.mapper.OrderMapper;
import com.suryadeep.openshop.repository.CartRepository;
import com.suryadeep.openshop.repository.OrderRepository;
import com.suryadeep.openshop.repository.VariantRepository;
import com.suryadeep.openshop.service.OrderService;
import com.suryadeep.openshop.service.UserService;
import com.suryadeep.openshop.util.PaginationUtils;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@AllArgsConstructor
@Service
@Transactional
public class OrderServiceImpl implements OrderService {

    private final UserService userService;
    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final VariantRepository variantRepository;
    private final OrderMapper orderMapper;

    private static final String ORDER_NOT_FOUND_MSG = "Order with ID %s not found";

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(OrderStatus.PENDING, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.PROCESSING, EnumSet.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(OrderStatus.SHIPPED, EnumSet.of(OrderStatus.DELIVERED));
        ALLOWED_TRANSITIONS.put(OrderStatus.DELIVERED, EnumSet.of(OrderStatus.REFUNDED));
        ALLOWED_TRANSITIONS.put(OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED_TRANSITIONS.put(OrderStatus.REFUNDED, EnumSet.noneOf(OrderStatus.class));
    }

    @Override
    @CacheEvict(value = "orders", allEntries = true)
    public OrderResponse createOrder(OrderRequest orderRequest) {
        log.info("Creating order for user with shipping address ID: {}", orderRequest.getShippingAddressId());

        User user = userService.getCurrentAuthenticatedUser();
        Cart cart = user.getCart();
        if (cart == null || cart.getCartItems() == null || cart.getCartItems().isEmpty()) {
            log.error("Cart is empty. Cannot create an order.");
            throw new IllegalStateException("Cart is empty. Cannot create an order.");
        }

        Address shippingAddress = user.getAddresses().stream()
                .filter(address -> address.getId() != null
                        && address.getId().equals(orderRequest.getShippingAddressId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Address with ID %s not found", orderRequest.getShippingAddressId())));

        Order order = new Order();
        order.setUser(user);
        order.setPaymentMethod(orderRequest.getPaymentMethod());
        order.setOrderNotes(orderRequest.getOrderNotes());

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalItemPrice = BigDecimal.ZERO;
        for (CartItem cartItem : cart.getCartItems()) {
            Variant cartVariant = cartItem.getVariant();
            if (cartVariant == null) {
                log.error("Cart item variant is missing. Cannot proceed with order creation.");
                throw new IllegalStateException("Cart item variant is missing. Cannot proceed with order creation.");
            }
            if (cartItem.getQuantity() <= 0) {
                throw new IllegalStateException("Cart item quantity must be greater than zero");
            }
            Variant variant = lockVariant(cartVariant);
            if (variant.getPrice() == null) {
                throw new IllegalStateException(
                        String.format("Variant %s has no price configured", variant.getName()));
            }
            if (variant.getProduct() != null && !variant.getProduct().isEnabled()) {
                throw new IllegalStateException(
                        String.format("Variant %s is no longer available", variant.getName()));
            }
            if (variant.getStock() != null) {
                if (variant.getStock() < cartItem.getQuantity()) {
                    throw new IllegalStateException(
                            String.format("Insufficient stock for variant %s", variant.getName()));
                }
                variant.setStock(variant.getStock() - cartItem.getQuantity());
                variantRepository.save(variant);
            }

            BigDecimal itemPrice = variant.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setVariant(variant);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPrice(itemPrice);
            orderItems.add(orderItem);
            totalItemPrice = totalItemPrice.add(itemPrice);
        }
        order.setOrderItems(orderItems);

        BigDecimal taxAmount = totalItemPrice.multiply(BigDecimal.valueOf(0.05));
        BigDecimal shippingPrice = BigDecimal.valueOf(150);

        order.setTotalItemPrice(totalItemPrice);
        order.setTaxAmount(taxAmount);
        order.setShippingPrice(shippingPrice);
        order.setTotalPrice(totalItemPrice.add(taxAmount).add(shippingPrice));
        order.setShippingAddress(shippingAddress);

        Order savedOrder = orderRepository.save(order);
        cart.getCartItems().clear();
        cartRepository.save(cart);

        log.info("Order created successfully with ID: {}", savedOrder.getId());
        return orderMapper.toResponse(savedOrder);
    }

    @Override
    @Cacheable(value = "orders", key = "'user_' + #root.target.getCurrentUserId() + '_order_' + #orderId")
    public OrderResponse getOrder(Long orderId) {
        log.info("Fetching order with ID: {}", orderId);
        User currentUser = userService.getCurrentAuthenticatedUser();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(String.format(ORDER_NOT_FOUND_MSG, orderId)));
        assertOrderOwner(order, currentUser, "access");
        return orderMapper.toResponse(order);
    }

    @Override
    @Cacheable(value = "orders", key = "'user_' + #root.target.getCurrentUserId()")
    public List<OrderResponse> getUserOrders() {
        User user = userService.getCurrentAuthenticatedUser();
        if (user == null) {
            log.error("Current authenticated user not found.");
            throw new IllegalStateException("Current authenticated user not found.");
        }

        List<Order> orders = orderRepository.findByUserId(user.getId());
        if (orders == null || orders.isEmpty()) {
            log.info("No orders found for user with ID: {}", user.getId());
            return Collections.emptyList();
        }

        return orders.stream()
                .map(order -> {
                    try {
                        return orderMapper.toResponse(order);
                    } catch (Exception e) {
                        log.error("Failed to map order to response", e);
                        throw new IllegalStateException("Failed to map order to response", e);
                    }
                }).toList();
    }

    @Override
    @Cacheable(value = "orders", key = "'user_' + #root.target.getCurrentUserId() + '_status_' + #status")
    public List<OrderResponse> getUserOrdersByStatus(OrderStatus status) {
        User user = userService.getCurrentAuthenticatedUser();
        log.info("Fetching orders for user with ID: {} and status: {}", user.getId(), status);
        return orderRepository.findByUserAndStatus(user, status)
                .stream()
                .map(orderMapper::toResponse)
                .toList();
    }

    @Override
    @Cacheable(value = "orders", key = "'status_' + #status + '_page_' + #page + '_size_' + #size")
    public Page<OrderResponse> getOrdersByStatus(OrderStatus status, int page, int size) {
        log.info("Fetching orders with status: {}, page: {}, and size: {}", status, page, size);
        return orderRepository.findByStatus(status, PaginationUtils.pageRequest(page, size)).map(orderMapper::toResponse);
    }

    @Override
    @Cacheable(value = "orders", key = "'all_page_' + #page + '_size_' + #size")
    public Page<OrderResponse> getOrders(int page, int size) {
        log.info("Fetching orders with page: {} and size: {}", page, size);
        return orderRepository.findAll(PaginationUtils.pageRequest(page, size)).map(orderMapper::toResponse);
    }

    @Override
    @CacheEvict(value = "orders", allEntries = true)
    public OrderResponse updateOrderStatus(Long orderId, OrderStatus newStatus) {
        log.info("Updating order status for order ID: {} to {}", orderId, newStatus);
        if (newStatus == null) {
            throw new IllegalArgumentException("Order status must not be null");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(String.format(ORDER_NOT_FOUND_MSG, orderId)));

        OrderStatus currentStatus = order.getStatus();
        if (currentStatus == newStatus) {
            return orderMapper.toResponse(order);
        }
        Set<OrderStatus> allowedNext = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, EnumSet.noneOf(OrderStatus.class));
        if (!allowedNext.contains(newStatus)) {
            throw new IllegalStateException(
                    String.format("Cannot change order status from %s to %s", currentStatus, newStatus));
        }

        if (newStatus == OrderStatus.CANCELLED) {
            restoreStock(order);
        }
        if ((newStatus == OrderStatus.CANCELLED || newStatus == OrderStatus.REFUNDED)
                && order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }
        order.setStatus(newStatus);
        orderRepository.save(order);

        log.info("Order status updated successfully for order ID: {}", orderId);
        return orderMapper.toResponse(order);
    }

    @Override
    @CacheEvict(value = "orders", allEntries = true)
    public String cancelOrder(Long orderId) {
        log.info("Cancelling order with ID: {}", orderId);
        User currentUser = userService.getCurrentAuthenticatedUser();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with ID: " + orderId));
        assertOrderOwner(order, currentUser, "cancel");

        OrderStatus currentStatus = order.getStatus();
        if (OrderStatus.CANCELLED.equals(currentStatus)) {
            log.warn("Order is already canceled.");
            throw new IllegalStateException("Order is already canceled.");
        }
        if (currentStatus == null || !EnumSet.of(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PROCESSING)
                .contains(currentStatus)) {
            log.warn("Order with status {} cannot be canceled.", currentStatus);
            throw new IllegalStateException("Order with status " + currentStatus + " cannot be canceled.");
        }

        restoreStock(order);
        order.setStatus(OrderStatus.CANCELLED);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }
        orderRepository.save(order);

        log.info("Order canceled successfully with ID: {}", orderId);
        return "Order canceled successfully!";
    }

    @Override
    @CacheEvict(value = "orders", allEntries = true)
    public boolean verifyPayment(Long orderId, String paymentRefNo) {
        log.info("Verifying payment for order ID: {} with reference number: {}", orderId, paymentRefNo);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(String.format(ORDER_NOT_FOUND_MSG, orderId)));
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.REFUNDED) {
            throw new IllegalStateException(
                    String.format("Cannot verify payment for %s order", order.getStatus()));
        }
        boolean matches = paymentRefNo != null && order.getPaymentRefNo() != null
                && order.getPaymentRefNo().equalsIgnoreCase(paymentRefNo);
        if (matches && order.getPaymentStatus() != PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.PAID);
            orderRepository.save(order);
        }
        return matches;
    }

    @Override
    @Cacheable(value = "orders", key = "'user_' + #root.target.getCurrentUserId() + '_invoice_' + #orderId")
    public byte[] downloadInvoice(Long orderId) {
        log.info("Downloading invoice for order with ID: {}", orderId);
        User currentUser = userService.getCurrentAuthenticatedUser();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(String.format(ORDER_NOT_FOUND_MSG, orderId)));
        assertOrderOwner(order, currentUser, "access");
        String invoiceText = "Invoice for Order #: " + order.getOrderNumber() + "\n"
                + "Total: " + order.getTotalPrice() + " " + order.getCurrencyCode();
        return invoiceText.getBytes(StandardCharsets.UTF_8);
    }

    private Variant lockVariant(Variant variant) {
        if (variant.getId() == null) {
            return variant;
        }
        return variantRepository.findByIdForUpdate(variant.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        String.format("Variant with ID %s not found", variant.getId())));
    }

    private void restoreStock(Order order) {
        if (order.getOrderItems() == null) {
            return;
        }
        for (OrderItem item : order.getOrderItems()) {
            Variant itemVariant = item.getVariant();
            if (itemVariant == null) {
                continue;
            }
            Variant variant = lockVariant(itemVariant);
            if (variant.getStock() != null) {
                variant.setStock(variant.getStock() + item.getQuantity());
                variantRepository.save(variant);
            }
        }
    }

    private void assertOrderOwner(Order order, User user, String action) {
        if (order.getUser() == null || user == null || user.getId() == null
                || !user.getId().equals(order.getUser().getId())) {
            throw new AccessDeniedException("You are not allowed to " + action + " this order");
        }
    }

    /**
     * Helper method to get the ID of the currently authenticated user.
     * Used for cache key generation.
     *
     * @return the ID of the currently authenticated user
     */
    public Long getCurrentUserId() {
        User user = userService.getCurrentAuthenticatedUser();
        return user.getId();
    }
}
