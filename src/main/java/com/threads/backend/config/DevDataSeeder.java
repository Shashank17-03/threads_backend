package com.threads.backend.config;

import java.math.BigDecimal;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.threads.backend.entity.InventoryEntity;
import com.threads.backend.entity.ProductEntity;
import com.threads.backend.entity.ProductVariantEntity;
import com.threads.backend.repository.InventoryRepository;
import com.threads.backend.repository.ProductRepository;
import com.threads.backend.repository.ProductVariantRepository;
import com.threads.backend.service.ProductSizeSupport;

// Loads sample men's clothing data for local development.
// Runs only with the "dev" profile and only when the products table is empty.
@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(DevDataSeeder.class);

    // Letter sizes for tops and jackets, waist sizes for jeans and trousers.
    private static final List<String> TOP_SIZES = ProductSizeSupport.TOP_SIZES;
    private static final List<String> WAIST_SIZES = ProductSizeSupport.WAIST_SIZES;

    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final InventoryRepository inventoryRepository;

    public DevDataSeeder(
            ProductRepository productRepository,
            ProductVariantRepository productVariantRepository,
            InventoryRepository inventoryRepository) {

        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Override
    public void run(String... args) {

        if (productRepository.count() > 0) {
            logger.info("Sample data skipped: products already exist.");
            return;
        }

        seedProduct("Classic White Oxford Shirt", "1499.00", "Shirts",
                "Crisp cotton oxford shirt with a button-down collar.", TOP_SIZES);
        seedProduct("Slim Fit Checked Shirt", "1299.00", "Shirts",
                "Soft checked shirt that works for office and weekends.", TOP_SIZES);
        seedProduct("Linen Casual Shirt", "1699.00", "Shirts",
                "Breathable linen shirt for warm days.", TOP_SIZES);
        seedProduct("Essential Crew Neck T-Shirt", "599.00", "T-Shirts",
                "Everyday 100% cotton crew neck tee.", TOP_SIZES);
        seedProduct("Graphic Print T-Shirt", "799.00", "T-Shirts",
                "Relaxed tee with a minimal chest print.", TOP_SIZES);
        seedProduct("Polo T-Shirt", "999.00", "T-Shirts",
                "Classic pique polo with a ribbed collar.", TOP_SIZES);
        seedProduct("Slim Fit Blue Jeans", "1899.00", "Jeans",
                "Stretch denim with a slim tapered leg.", WAIST_SIZES);
        seedProduct("Straight Fit Black Jeans", "1999.00", "Jeans",
                "Dark black denim with a straight leg.", WAIST_SIZES);
        seedProduct("Chino Trousers", "1599.00", "Trousers",
                "Smart-casual cotton chinos.", WAIST_SIZES);
        seedProduct("Jogger Pants", "1199.00", "Trousers",
                "Comfortable joggers with an elastic waist.", TOP_SIZES);
        seedProduct("Pullover Hoodie", "1799.00", "Hoodies",
                "Fleece-lined hoodie with a kangaroo pocket.", TOP_SIZES);
        seedProduct("Denim Jacket", "2499.00", "Jackets",
                "Classic denim jacket with a regular fit.", TOP_SIZES);

        logger.info("Sample products, variants and inventory created.");
    }

    // Creates one product with a variant and a stock record for each given size.
    private void seedProduct(
            String name,
            String price,
            String category,
            String description,
            List<String> sizes) {

        String imageUrl = "https://placehold.co/600x800/png?text="
                + name.replace(' ', '+');

        ProductEntity product = productRepository.save(
                new ProductEntity(
                        name,
                        new BigDecimal(price),
                        category,
                        description,
                        imageUrl));

        for (String size : sizes) {

            String sku = "THR-" + product.getId() + "-" + size;

            ProductVariantEntity variant = productVariantRepository.save(
                    new ProductVariantEntity(product, size, sku));

            inventoryRepository.save(
                    new InventoryEntity(variant, 25, 0, 5));
        }
    }
}
