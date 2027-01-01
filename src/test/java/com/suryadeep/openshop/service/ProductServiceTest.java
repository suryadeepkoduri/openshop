package com.suryadeep.openshop.service;

import com.suryadeep.openshop.dto.request.ProductRequest;
import com.suryadeep.openshop.dto.response.ProductResponse;
import com.suryadeep.openshop.entity.Category;
import com.suryadeep.openshop.entity.Product;
import com.suryadeep.openshop.exception.CategoryNotFoundException;
import com.suryadeep.openshop.mapper.EntityMapper;
import com.suryadeep.openshop.repository.CategoryRepository;
import com.suryadeep.openshop.repository.ImageRepository;
import com.suryadeep.openshop.repository.ProductRepository;
import com.suryadeep.openshop.service.implementation.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ImageRepository imageRepository;

    @Mock
    private EntityMapper entityMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testAddProduct() {
        ProductRequest productRequest = new ProductRequest();
        productRequest.setName("Laptop");
        productRequest.setDescription("Gaming Laptop");
        productRequest.setCategoryId(1L);

        Product product = new Product();
        product.setId(1L);
        product.setName("Laptop");
        product.setDescription("Gaming Laptop");

        Category category = new Category();
        category.setId(1L);
        category.setName("Electronics");

        when(entityMapper.toProductEntity(any(ProductRequest.class))).thenReturn(product);
        when(categoryRepository.findById(any(Long.class))).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenReturn(product);
        when(entityMapper.toProductResponse(any(Product.class))).thenReturn(new ProductResponse());

        ProductResponse productResponse = productService.addProduct(productRequest);

        assertNotNull(productResponse);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    void testAddProductWhenCategoryNotFound() {
        ProductRequest productRequest = new ProductRequest();
        productRequest.setName("Tablet");
        productRequest.setDescription("Android Tablet");
        productRequest.setCategoryId(99L);

        when(categoryRepository.findById(any(Long.class))).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () -> productService.addProduct(productRequest));

        verify(categoryRepository, times(1)).findById(any(Long.class));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void testAddProductWithInvalidData() {
        ProductRequest productRequest = new ProductRequest();
        productRequest.setName(""); // Invalid name
        productRequest.setDescription("Invalid product");

        when(entityMapper.toProductEntity(any(ProductRequest.class))).thenThrow(IllegalArgumentException.class);

        assertThrows(IllegalArgumentException.class, () -> productService.addProduct(productRequest));

        verify(entityMapper, times(1)).toProductEntity(any(ProductRequest.class));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void testAddProductWhenRepositoryThrowsException() {
        ProductRequest productRequest = new ProductRequest();
        productRequest.setName("Phone");
        productRequest.setDescription("Smartphone");
        productRequest.setCategoryId(2L);

        Product product = new Product();
        product.setName("Phone");
        product.setDescription("Smartphone");

        Category category = new Category();
        category.setId(2L);
        category.setName("Mobiles");

        when(entityMapper.toProductEntity(any(ProductRequest.class))).thenReturn(product);
        when(categoryRepository.findById(any(Long.class))).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenThrow(RuntimeException.class);

        assertThrows(RuntimeException.class, () -> productService.addProduct(productRequest));

        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    void testUpdateProduct() {
        Long productId = 1L;
        ProductRequest productRequest = new ProductRequest();
        productRequest.setName("Laptop");
        productRequest.setDescription("Gaming Laptop");
        productRequest.setCategoryId(1L);

        Product existingProduct = new Product();
        existingProduct.setId(productId);
        existingProduct.setName("Old Laptop");
        existingProduct.setDescription("Old Description");

        Category category = new Category();
        category.setId(1L);
        category.setName("Electronics");

        when(productRepository.findById(productId)).thenReturn(Optional.of(existingProduct));
        when(categoryRepository.findById(any(Long.class))).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenReturn(existingProduct);
        when(entityMapper.toProductResponse(any(Product.class))).thenReturn(new ProductResponse());

        ProductResponse productResponse = productService.updateProduct(productRequest, productId);

        assertNotNull(productResponse);
        verify(productRepository, times(1)).findById(productId);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    @Test
    void testDeleteProduct() {
        Long productId = 1L;
        Product product = new Product();
        product.setId(productId);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        productService.deleteProduct(productId);

        verify(productRepository, times(1)).findById(productId);
        verify(productRepository, times(1)).delete(any(Product.class));
    }

    @Test
    void testFindAllPaginated() {
        int page = 0;
        int size = 10;
        List<Product> products = List.of(new Product(), new Product());
        Page<Product> productPage = new PageImpl<>(products);

        when(productRepository.findAllEnabled(PageRequest.of(page, size))).thenReturn(productPage);
        when(entityMapper.toProductResponse(any(Product.class))).thenReturn(new ProductResponse());

        Page<ProductResponse> productResponses = productService.findAllPaginated(page, size);

        assertNotNull(productResponses);
        assertEquals(2, productResponses.getTotalElements());
        verify(productRepository, times(1)).findAllEnabled(PageRequest.of(page, size));
    }

    @Test
    void testGetProductById() {
        Long productId = 1L;
        Product product = new Product();
        product.setId(productId);
        product.setEnabled(true);

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(entityMapper.toProductResponse(any(Product.class))).thenReturn(new ProductResponse());

        ProductResponse productResponse = productService.getProduct(productId);

        assertNotNull(productResponse);
        verify(productRepository, times(1)).findById(productId);
    }

    @Test
    void testUpdateProductReplacesImages() {
        Long productId = 1L;
        ProductRequest productRequest = new ProductRequest();
        productRequest.setName("Laptop");
        productRequest.setCategoryId(1L);
        productRequest.setImageUrls(List.of("https://example.com/a.jpg"));

        Product existingProduct = new Product();
        existingProduct.setId(productId);

        Category category = new Category();
        category.setId(1L);

        com.suryadeep.openshop.entity.Image oldImage = new com.suryadeep.openshop.entity.Image();
        oldImage.setId(9L);
        existingProduct.setImages(new java.util.ArrayList<>(List.of(oldImage)));

        when(productRepository.findById(productId)).thenReturn(Optional.of(existingProduct));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(imageRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(entityMapper.toProductResponse(any(Product.class))).thenReturn(new ProductResponse());

        productService.updateProduct(productRequest, productId);

        org.junit.jupiter.api.Assertions.assertEquals(1, existingProduct.getImages().size());
        org.junit.jupiter.api.Assertions.assertEquals("https://example.com/a.jpg",
                existingProduct.getImages().get(0).getImageUrl());
        verify(imageRepository, times(1)).deleteAll(List.of(oldImage));
    }

    @Test
    void testFindAllPaginatedRejectsInvalidPageSize() {
        assertThrows(IllegalArgumentException.class, () -> productService.findAllPaginated(0, 1000));
        assertThrows(IllegalArgumentException.class, () -> productService.findAllPaginated(-1, 10));
        verifyNoInteractions(productRepository);
    }

    @Test
    void testDeleteProductRemovesOrphanedImages() {
        Product product = new Product();
        product.setId(1L);
        com.suryadeep.openshop.entity.Image image = new com.suryadeep.openshop.entity.Image();
        image.setId(5L);
        product.setImages(new java.util.ArrayList<>(List.of(image)));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.deleteProduct(1L);

        verify(productRepository, times(1)).delete(product);
        verify(productRepository, times(1)).flush();
        verify(imageRepository, times(1)).deleteAll(List.of(image));
    }
}
