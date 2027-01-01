package com.suryadeep.openshop.service.implementation;

import com.suryadeep.openshop.dto.response.AdminStatsResponse;
import com.suryadeep.openshop.entity.enums.OrderStatus;
import com.suryadeep.openshop.repository.CategoryRepository;
import com.suryadeep.openshop.repository.OrderRepository;
import com.suryadeep.openshop.repository.ProductRepository;
import com.suryadeep.openshop.service.AdminStatsService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumSet;

@Service
@AllArgsConstructor
@Transactional(readOnly = true)
public class AdminStatsServiceImpl implements AdminStatsService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;

    @Override
    public AdminStatsResponse getStats() {
        BigDecimal revenue = orderRepository.sumRevenueExcluding(
                EnumSet.of(OrderStatus.CANCELLED, OrderStatus.REFUNDED));
        return new AdminStatsResponse(
                productRepository.count(),
                categoryRepository.count(),
                orderRepository.count(),
                revenue == null ? BigDecimal.ZERO : revenue);
    }
}
