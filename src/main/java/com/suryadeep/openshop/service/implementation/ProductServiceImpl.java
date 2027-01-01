package com.suryadeep.openshop.service.implementation;

import com.suryadeep.openshop.dto.request.ProductRequest;
import com.suryadeep.openshop.dto.request.VariantRequest;
import com.suryadeep.openshop.dto.response.ProductResponse;
import com.suryadeep.openshop.entity.Category;
import com.suryadeep.openshop.entity.Image;
import com.suryadeep.openshop.entity.Product;
import com.suryadeep.openshop.entity.Variant;
import com.suryadeep.openshop.exception.CategoryNotFoundException;
import com.suryadeep.openshop.exception.ProductNotFoundException;
import com.suryadeep.openshop.mapper.EntityMapper;
import com.suryadeep.openshop.repository.CategoryRepository;
import com.suryadeep.openshop.repository.ImageRepository;
import com.suryadeep.openshop.repository.ProductRepository;
import com.suryadeep.openshop.service.ProductService;
import com.suryadeep.openshop.util.PaginationUtils;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@AllArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

    private final EntityMapper entityMapper;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ImageRepository imageRepository;

    @Override
    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public ProductResponse addProduct(ProductRequest productRequest) {
        log.info("Adding new product: {}", productRequest.getName());

        Product product = entityMapper.toProductEntity(productRequest);

        try {
            Category category = categoryRepository.findById(productRequest.getCategoryId())
                    .orElseThrow(() -> new CategoryNotFoundException(
                            String.format("Category with ID %s not found", productRequest.getCategoryId())));
            product.setCategory(category);
            product.setEnabled(productRequest.getEnabled() == null || productRequest.getEnabled());
            product.setImages(persistImages(productRequest.getImageUrls()));
            log.debug("Associated product with category ID: {}", category.getId());

            if (productRequest.getVariants() != null) {
                List<Variant> variants = productRequest.getVariants().stream()
                        .map(entityMapper::toVariantEntity)
                        .toList();
                variants.forEach(variant -> variant.setProduct(product));
                product.setVariants(new ArrayList<>(variants));
                log.debug("Added {} variants to product", variants.size());
            }

            Product savedProduct = productRepository.save(product);
            log.info("Successfully added product with ID: {}", savedProduct.getId());
            return entityMapper.toProductResponse(savedProduct);
        } catch (CategoryNotFoundException e) {
            log.error("Failed to add product. Category not found: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error while adding product: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public ProductResponse updateProduct(ProductRequest productRequest, Long id) {
        log.info("Updating product with ID: {}", id);

        try {
            Product existingProduct = productRepository.findById(id)
                    .orElseThrow(ProductNotFoundException::new);
            log.debug("Found existing product: {}", existingProduct.getName());

            existingProduct.setName(productRequest.getName());
            existingProduct.setDescription(productRequest.getDescription());
            if (productRequest.getEnabled() != null) {
                existingProduct.setEnabled(productRequest.getEnabled());
            }
            log.debug("Updated basic product information");

            Category category = categoryRepository.findById(productRequest.getCategoryId())
                    .orElseThrow(() -> new CategoryNotFoundException(
                            String.format("Category with ID %s not found", productRequest.getCategoryId())));
            existingProduct.setCategory(category);
            log.debug("Updated product category to ID: {}", category.getId());

            if (productRequest.getVariants() != null) {
                updateVariants(existingProduct, productRequest.getVariants());
            }

            if (productRequest.getImageUrls() != null) {
                List<Image> oldImages = existingProduct.getImages() == null
                        ? new ArrayList<>()
                        : new ArrayList<>(existingProduct.getImages());
                existingProduct.setImages(persistImages(productRequest.getImageUrls()));
                productRepository.saveAndFlush(existingProduct);
                if (!oldImages.isEmpty()) {
                    imageRepository.deleteAll(oldImages);
                }
            }

            Product updatedProduct = productRepository.save(existingProduct);
            log.info("Successfully updated product with ID: {}", updatedProduct.getId());
            return entityMapper.toProductResponse(updatedProduct);
        } catch (ProductNotFoundException e) {
            log.error("Failed to update product. Product with ID {} not found", id);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error while updating product with ID {}: {}", id, e.getMessage(), e);
            throw e;
        }
    }

    private List<Image> persistImages(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            return new ArrayList<>();
        }
        List<Image> images = new ArrayList<>();
        for (String rawUrl : imageUrls) {
            if (rawUrl == null || rawUrl.isBlank()) {
                continue;
            }
            String url = rawUrl.trim();
            if (url.length() > 1000) {
                throw new IllegalArgumentException("Image URL must be at most 1000 characters");
            }
            if (!(url.startsWith("http://") || url.startsWith("https://") || url.startsWith("/"))) {
                throw new IllegalArgumentException("Image URL must start with http://, https:// or /");
            }
            Image image = new Image();
            image.setImageUrl(url);
            image.setName(url.substring(url.lastIndexOf('/') + 1));
            images.add(image);
        }
        if (images.size() > 10) {
            throw new IllegalArgumentException("A product can have at most 10 images");
        }
        return new ArrayList<>(imageRepository.saveAll(images));
    }

    /**
     * Updates variants in place when an id is supplied, adds new variants, and removes
     * variants that are no longer present. Orphan removal deletes removed variants.
     */
    private void updateVariants(Product product, List<VariantRequest> variantRequests) {
        List<Variant> variants = product.getVariants();
        if (variants == null) {
            variants = new ArrayList<>();
            product.setVariants(variants);
        }

        Map<Long, Variant> existingById = new LinkedHashMap<>();
        for (Variant variant : variants) {
            if (variant.getId() != null) {
                existingById.put(variant.getId(), variant);
            }
        }

        for (VariantRequest request : variantRequests) {
            Variant variant = request.getId() != null ? existingById.remove(request.getId()) : null;
            if (variant == null) {
                variant = new Variant();
                variant.setProduct(product);
                variants.add(variant);
            }
            variant.setName(request.getName());
            variant.setPrice(request.getPrice());
            variant.setStock(request.getStockQuantity());
        }

        if (!existingById.isEmpty()) {
            variants.removeAll(existingById.values());
        }
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "#productId")
    public ProductResponse getProduct(Long productId) {
        log.debug("Retrieving product with ID: {}", productId);
        try {
            Product product = productRepository.findById(productId)
                    .orElseThrow(ProductNotFoundException::new);
            if (!product.isEnabled()) {
                throw new ProductNotFoundException();
            }
            log.debug("Successfully retrieved product: {}", product.getName());
            return entityMapper.toProductResponse(product);
        } catch (ProductNotFoundException e) {
            log.warn("Product with ID {} not found", productId);
            throw e;
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public void deleteProduct(Long productId) {
        log.info("Deleting product with ID: {}", productId);
        try {
            Product product = productRepository.findById(productId)
                    .orElseThrow(ProductNotFoundException::new);
            log.debug("Found product to delete: {}", product.getName());

            List<Image> images = product.getImages() == null
                    ? new ArrayList<>()
                    : new ArrayList<>(product.getImages());
            productRepository.delete(product);
            productRepository.flush();
            if (!images.isEmpty()) {
                imageRepository.deleteAll(images);
            }
            log.info("Successfully deleted product with ID: {}", productId);
        } catch (ProductNotFoundException e) {
            log.error("Failed to delete product. Product with ID {} not found", productId);
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error while deleting product with ID {}: {}", productId, e.getMessage(), e);
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "'allProducts'")
    public List<ProductResponse> getAllProducts() {
        log.debug("Retrieving all products");
        List<Product> products = productRepository.findAllEnabled();
        List<ProductResponse> productResponses = new ArrayList<>();
        for (Product p : products) {
            productResponses.add(entityMapper.toProductResponse(p));
        }
        log.debug("Retrieved {} products", products.size());
        return productResponses;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "'page_' + #page + '_size_' + #size")
    public Page<ProductResponse> findAllPaginated(int page, int size) {
        log.debug("Retrieving paginated products - page: {}, size: {}", page, size);
        Page<ProductResponse> productResponses = productRepository.findAllEnabled(PaginationUtils.pageRequest(page, size))
                .map(entityMapper::toProductResponse);
        log.debug("Retrieved {} products (page {} of {})",
                productResponses.getNumberOfElements(),
                productResponses.getNumber() + 1,
                productResponses.getTotalPages());
        return productResponses;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "'category_' + #categoryId")
    public List<ProductResponse> getProductsByCategory(Long categoryId) {
        log.debug("Retrieving products for category ID: {}", categoryId);
        List<Product> products = productRepository.findAllEnabledByCategoryId(categoryId);
        List<ProductResponse> productResponses = new ArrayList<>();
        for (Product p : products) {
            productResponses.add(entityMapper.toProductResponse(p));
        }
        log.debug("Retrieved {} products for category ID: {}", products.size(), categoryId);
        return productResponses;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "'category_' + #categoryId + '_page_' + #page + '_size_' + #size")
    public Page<ProductResponse> findByCategoryPaginated(Long categoryId, int page, int size) {
        log.debug("Retrieving paginated products for category ID: {} - page: {}, size: {}", categoryId, page, size);
        Page<ProductResponse> productResponses = productRepository.findAllEnabledByCategoryId(categoryId, PaginationUtils.pageRequest(page, size))
                .map(entityMapper::toProductResponse);
        log.debug("Retrieved {} products for category ID: {} (page {} of {})",
                productResponses.getNumberOfElements(),
                categoryId,
                productResponses.getNumber() + 1,
                productResponses.getTotalPages());
        return productResponses;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "products", key = "'admin_page_' + #page + '_size_' + #size")
    public Page<ProductResponse> findAllPaginatedForAdmin(int page, int size) {
        log.debug("Retrieving paginated products for admin - page: {}, size: {}", page, size);
        return productRepository.findAll(PaginationUtils.pageRequest(page, size))
                .map(entityMapper::toProductResponse);
    }
}
