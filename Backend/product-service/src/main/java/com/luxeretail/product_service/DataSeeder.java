package com.luxeretail.product_service;

import com.luxeretail.product_service.model.Category;
import com.luxeretail.product_service.model.Product;
import com.luxeretail.product_service.repository.CategoryRepository;
import com.luxeretail.product_service.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class DataSeeder implements CommandLineRunner {

    private final ProductRepository products;
    private final CategoryRepository categories;

    public DataSeeder(ProductRepository products, CategoryRepository categories) {
        this.products = products;
        this.categories = categories;
    }

    @Override
    public void run(String... args) {
        if (products.count() > 0) return;

        Category electronics = category("Electronics");
        Category fashion = category("Fashion");
        Category home = category("Home");
        Category accessories = category("Accessories");

        add("Wireless Earbuds", "True wireless earbuds with charging case", "129.00", electronics, "79.00");
        add("Smartwatch", "Fitness and notification smartwatch", "249.00", electronics, "169.00");
        add("Bluetooth Speaker", "Portable waterproof speaker", "89.00", electronics, null);
        add("Power Bank 20000mAh", "Fast charging power bank", "49.00", electronics, "29.00");
        add("Luxe Runner Sneakers", "Lightweight everyday sneakers", "120.00", fashion, "79.00");
        add("Leather Wallet", "Slim genuine leather wallet", "65.00", fashion, null);
        add("Aviator Sunglasses", "UV protected metal frame sunglasses", "95.00", fashion, "59.00");
        add("Coffee Maker", "12 cup programmable coffee maker", "159.00", home, null);
        add("Desk Lamp", "Adjustable LED desk lamp", "45.00", home, null);
        add("Canvas Backpack", "Everyday 20L backpack", "75.00", accessories, "49.00");
        add("Classic Wrist Watch", "Stainless steel analog watch", "199.00", accessories, null);
        add("Noise Cancelling Headphones", "Over ear wireless headphones", "299.00", electronics, "199.00");
    }

    private Category category(String name) {
        Category c = new Category();
        c.setName(name);
        return categories.save(c);
    }

    private void add(String name, String description, String price, Category category, String salePrice) {
        Product p = new Product();
        p.setName(name);
        p.setDescription(description);
        p.setPrice(new BigDecimal(price));
        p.setCategory(category);
        if (salePrice != null) {
            p.setFlashSale(true);
            p.setSalePrice(new BigDecimal(salePrice));
            p.setSaleStart(Instant.now().minus(1, ChronoUnit.HOURS));
            p.setSaleEnd(Instant.now().plus(24, ChronoUnit.HOURS));
        }
        products.save(p);
    }
}