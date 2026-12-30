package com.suryadeep.openshop.repository;

import com.suryadeep.openshop.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByCategoryId(Long categoryId);

    Page<Product> findAllByCategoryId(Long categoryId, Pageable pageable);

    @Query("select p from Product p where p.isEnabled = true")
    List<Product> findAllEnabled();

    @Query("select p from Product p where p.isEnabled = true")
    Page<Product> findAllEnabled(Pageable pageable);

    @Query("select p from Product p where p.category.id = :categoryId and p.isEnabled = true")
    List<Product> findAllEnabledByCategoryId(@Param("categoryId") Long categoryId);

    @Query("select p from Product p where p.category.id = :categoryId and p.isEnabled = true")
    Page<Product> findAllEnabledByCategoryId(@Param("categoryId") Long categoryId, Pageable pageable);
}
