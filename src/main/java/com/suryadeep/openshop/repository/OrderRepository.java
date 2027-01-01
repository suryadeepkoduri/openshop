package com.suryadeep.openshop.repository;

import com.suryadeep.openshop.entity.Order;
import com.suryadeep.openshop.entity.User;
import com.suryadeep.openshop.entity.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserId(Long id);

    List<Order> findByUserAndStatus(User user, OrderStatus status);

    Page<Order> findByStatus(OrderStatus status, Pageable pageable);

    @Query("select coalesce(sum(o.totalPrice), 0) from Order o where o.status not in :excluded")
    BigDecimal sumRevenueExcluding(@Param("excluded") Collection<OrderStatus> excluded);
}
