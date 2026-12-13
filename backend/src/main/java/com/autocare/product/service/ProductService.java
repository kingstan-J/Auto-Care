package com.autocare.product.service;

import com.autocare.common.exception.BusinessException;
import com.autocare.common.exception.ResourceNotFoundException;
import com.autocare.product.dto.CreateProductRequest;
import com.autocare.product.dto.ProductResponse;
import com.autocare.product.dto.StockMovementResponse;
import com.autocare.product.dto.UpdateStockRequest;
import com.autocare.product.dto.VehicleFitmentDto;
import com.autocare.product.model.Product;
import com.autocare.product.model.ProductCategory;
import com.autocare.product.model.StockMovement;
import com.autocare.product.model.StockMovementReason;
import com.autocare.product.model.VehicleFitment;
import com.autocare.product.repository.ProductRepository;
import com.autocare.product.repository.StockMovementRepository;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final MongoTemplate mongoTemplate;

    public ProductService(
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            MongoTemplate mongoTemplate
    ) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public List<String> listCategories() {
        return Arrays.stream(ProductCategory.values())
                .map(ProductCategory::getDisplayName)
                .toList();
    }

    public List<ProductResponse> listPublicProducts(
            String search,
            String category,
            String brand,
            String model,
            Integer year,
            String fuelType,
            boolean inStockOnly,
            String sort
    ) {
        ProductCategory catFilter = null;
        if (category != null && !category.isBlank() && !"All".equalsIgnoreCase(category.trim())) {
            try {
                catFilter = ProductCategory.fromValue(category);
            } catch (IllegalArgumentException ex) {
                throw new BusinessException(ex.getMessage(), HttpStatus.BAD_REQUEST);
            }
        }

        boolean hasVehicleFilter = (brand != null && !brand.isBlank())
                || (model != null && !model.isBlank())
                || year != null
                || (fuelType != null && !fuelType.isBlank());
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        ProductCategory finalCat = catFilter;

        Comparator<Product> comparator = switch (sort == null ? "newest" : sort) {
            case "price_asc" -> Comparator.comparing(Product::getPrice, Comparator.nullsLast(BigDecimal::compareTo));
            case "price_desc" -> Comparator.comparing(Product::getPrice, Comparator.nullsLast(BigDecimal::compareTo)).reversed();
            case "name_asc" -> Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing(Product::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
        };

        return productRepository.findAllByActiveTrueOrderByCreatedAtDesc().stream()
                .filter(p -> finalCat == null || p.getCategory() == finalCat)
                .filter(p -> !inStockOnly || p.getStockQuantity() > 0)
                .filter(p -> q.isEmpty()
                        || (p.getName() != null && p.getName().toLowerCase(Locale.ROOT).contains(q))
                        || (p.getSku() != null && p.getSku().toLowerCase(Locale.ROOT).contains(q))
                        || (p.getSummary() != null && p.getSummary().toLowerCase(Locale.ROOT).contains(q))
                        || (p.getBrand() != null && p.getBrand().toLowerCase(Locale.ROOT).contains(q)))
                .filter(p -> !hasVehicleFilter || matchesVerifiedFitment(p, brand, model, year, fuelType))
                .sorted(comparator)
                .map(ProductResponse::from)
                .toList();
    }

    public ProductResponse getPublicProduct(String productId) {
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Spare part not found"));
        if (!p.isActive()) {
            throw new ResourceNotFoundException("Spare part is currently unavailable");
        }
        return ProductResponse.from(p);
    }

    public List<ProductResponse> listAllAdminProducts() {
        return productRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(ProductResponse::from)
                .toList();
    }

    public ProductResponse createProduct(CreateProductRequest request, String adminUserId) {
        String normalizedSku = request.sku().trim().toUpperCase(Locale.ROOT);
        if (productRepository.existsBySkuIgnoreCase(normalizedSku)) {
            throw new BusinessException("SKU '" + normalizedSku + "' is already registered", HttpStatus.CONFLICT);
        }

        ProductCategory category;
        try {
            category = ProductCategory.fromValue(request.category());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ex.getMessage(), HttpStatus.BAD_REQUEST);
        }

        Product product = new Product();
        applyProductFields(product, request, normalizedSku, category);
        product.setStockQuantity(request.stockQuantity());
        product.setActive(request.active() == null || request.active());
        product.setSoldByWorkshop(true);

        Product saved = productRepository.save(product);
        if (saved.getStockQuantity() > 0) {
            recordStockMovement(
                    saved,
                    saved.getStockQuantity(),
                    0,
                    saved.getStockQuantity(),
                    StockMovementReason.INITIAL_STOCK,
                    null,
                    adminUserId,
                    "Initial stock added upon product creation"
            );
        }
        return ProductResponse.from(saved);
    }

    public ProductResponse updateProduct(String productId, CreateProductRequest request, String adminUserId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Spare part not found"));

        String normalizedSku = request.sku().trim().toUpperCase(Locale.ROOT);
        if (!product.getSku().equalsIgnoreCase(normalizedSku) && productRepository.existsBySkuIgnoreCase(normalizedSku)) {
            throw new BusinessException("Another product already uses SKU '" + normalizedSku + "'", HttpStatus.CONFLICT);
        }

        ProductCategory category;
        try {
            category = ProductCategory.fromValue(request.category());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ex.getMessage(), HttpStatus.BAD_REQUEST);
        }

        int previousStock = product.getStockQuantity();
        applyProductFields(product, request, normalizedSku, category);
        product.setStockQuantity(request.stockQuantity());
        if (request.active() != null) {
            product.setActive(request.active());
        }
        product.setSoldByWorkshop(true);

        Product saved = productRepository.save(product);
        int diff = saved.getStockQuantity() - previousStock;
        if (diff != 0) {
            recordStockMovement(
                    saved,
                    diff,
                    previousStock,
                    saved.getStockQuantity(),
                    StockMovementReason.ADMIN_ADJUSTMENT,
                    null,
                    adminUserId,
                    "Stock updated via product edit"
            );
        }
        return ProductResponse.from(saved);
    }

    public ProductResponse adjustStock(String productId, UpdateStockRequest request, String adminUserId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Spare part not found"));

        if (request.newStock() == null && request.adjustment() == null) {
            throw new BusinessException("Specify either newStock or stock adjustment", HttpStatus.BAD_REQUEST);
        }

        int targetStock = request.newStock() != null
                ? request.newStock()
                : product.getStockQuantity() + request.adjustment();

        if (targetStock < 0) {
            throw new BusinessException("Stock quantity cannot be negative", HttpStatus.BAD_REQUEST);
        }

        int previousStock = product.getStockQuantity();
        int diff = targetStock - previousStock;
        product.setStockQuantity(targetStock);
        Product saved = productRepository.save(product);

        if (diff != 0) {
            recordStockMovement(
                    saved,
                    diff,
                    previousStock,
                    targetStock,
                    StockMovementReason.ADMIN_ADJUSTMENT,
                    null,
                    adminUserId,
                    request.notes() != null && !request.notes().isBlank()
                            ? request.notes().trim()
                            : "Manual workshop inventory adjustment"
            );
        }
        return ProductResponse.from(saved);
    }

    public ProductResponse setProductStatus(String productId, boolean active) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Spare part not found"));
        product.setActive(active);
        return ProductResponse.from(productRepository.save(product));
    }

    public void deleteProduct(String productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Spare part not found"));
        boolean referencedInOrders = mongoTemplate.exists(
                Query.query(Criteria.where("items.productId").is(productId)),
                "orders"
        );
        if (referencedInOrders) {
            throw new BusinessException(
                    "Cannot delete product referenced by existing orders; deactivate it instead.",
                    HttpStatus.CONFLICT
            );
        }
        productRepository.delete(product);
    }

    public List<StockMovementResponse> listProductStockMovements(String productId) {
        return stockMovementRepository.findAllByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(StockMovementResponse::from)
                .toList();
    }

    public List<StockMovementResponse> listRecentStockMovements() {
        return stockMovementRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(StockMovementResponse::from)
                .toList();
    }

    /**
     * Atomically decrements stock only if product is active and stockQuantity >= quantity.
     * Prevents race-condition overselling and negative inventory under concurrent checkouts.
     */
    public Product atomicReserveStock(String productId, int quantity, String orderRef, String actorUserId) {
        if (quantity <= 0) {
            throw new BusinessException("Quantity must be at least 1", HttpStatus.BAD_REQUEST);
        }
        Query query = Query.query(
                Criteria.where("_id").is(productId)
                        .and("active").is(true)
                        .and("stockQuantity").gte(quantity)
        );
        Update update = new Update()
                .inc("stockQuantity", -quantity)
                .set("updatedAt", Instant.now());

        Product updated = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Product.class
        );

        if (updated == null) {
            Product existing = productRepository.findById(productId).orElse(null);
            if (existing == null || !existing.isActive()) {
                throw new BusinessException("Requested spare part is unavailable", HttpStatus.BAD_REQUEST);
            }
            throw new BusinessException(
                    "Insufficient stock for " + existing.getName()
                            + " (available: " + existing.getStockQuantity() + ", requested: " + quantity + ")",
                    HttpStatus.CONFLICT
            );
        }

        int newStock = updated.getStockQuantity();
        int previousStock = newStock + quantity;
        recordStockMovement(
                updated,
                -quantity,
                previousStock,
                newStock,
                StockMovementReason.ORDER_RESERVED,
                orderRef,
                actorUserId,
                "Reserved for customer order " + orderRef
        );
        return updated;
    }

    public void atomicRestoreStock(
            String productId,
            int quantity,
            StockMovementReason reason,
            String orderRef,
            String actorUserId,
            String notes
    ) {
        if (quantity <= 0) {
            return;
        }
        Query query = Query.query(Criteria.where("_id").is(productId));
        Update update = new Update()
                .inc("stockQuantity", quantity)
                .set("updatedAt", Instant.now());
        Product updated = mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                Product.class
        );
        if (updated != null) {
            int newStock = updated.getStockQuantity();
            int previousStock = newStock - quantity;
            recordStockMovement(
                    updated,
                    quantity,
                    previousStock,
                    newStock,
                    reason,
                    orderRef,
                    actorUserId,
                    notes
            );
        }
    }

    private void recordStockMovement(
            Product product,
            int changeQuantity,
            int previousStock,
            int newStock,
            StockMovementReason reason,
            String referenceId,
            String actorUserId,
            String notes
    ) {
        StockMovement movement = new StockMovement();
        movement.setProductId(product.getId());
        movement.setSku(product.getSku());
        movement.setProductName(product.getName());
        movement.setChangeQuantity(changeQuantity);
        movement.setPreviousStock(previousStock);
        movement.setNewStock(newStock);
        movement.setReason(reason);
        movement.setReferenceId(referenceId);
        movement.setActorUserId(actorUserId);
        movement.setNotes(notes);
        stockMovementRepository.save(movement);
    }

    private void applyProductFields(
            Product product,
            CreateProductRequest request,
            String normalizedSku,
            ProductCategory category
    ) {
        product.setSku(normalizedSku);
        product.setName(request.name().trim());
        product.setCategory(category);
        product.setBrand(request.brand() != null && !request.brand().isBlank()
                ? request.brand().trim()
                : "AutoCare Workshop OEM");
        product.setSummary(request.summary() != null ? request.summary().trim() : null);
        product.setDescription(request.description() != null ? request.description().trim() : null);
        product.setPrice(request.price().setScale(2, RoundingMode.HALF_UP));
        product.setImageUrl(request.imageUrl() != null && !request.imageUrl().isBlank()
                ? request.imageUrl().trim()
                : null);
        product.setImages(request.images() != null
                ? request.images().stream().filter(s -> s != null && !s.isBlank()).map(String::trim).toList()
                : List.of());
        product.setSpecs(request.specs() != null ? new LinkedHashMap<>(request.specs()) : new LinkedHashMap<>());
        product.setUniversalFit(request.universalFit());
        product.setCompatibleVehicles(request.compatibleVehicles() != null
                ? request.compatibleVehicles().stream().map(VehicleFitmentDto::toModel).toList()
                : List.of());
    }

    /**
     * Never claims compatibility unless verified VehicleFitment entries match all provided vehicle attributes.
     */
    private boolean matchesVerifiedFitment(
            Product p,
            String brand,
            String model,
            Integer year,
            String fuelType
    ) {
        List<VehicleFitment> fitments = p.getCompatibleVehicles();
        if (fitments == null || fitments.isEmpty()) {
            return false;
        }
        return fitments.stream().anyMatch(f -> f.matches(brand, model, year, fuelType));
    }
}
