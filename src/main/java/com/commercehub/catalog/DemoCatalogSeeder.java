package com.commercehub.catalog;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
public class DemoCatalogSeeder implements ApplicationRunner {
    private final Environment environment;
    private final JdbcTemplate jdbc;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final CatalogService catalog;

    DemoCatalogSeeder(Environment environment, JdbcTemplate jdbc, CategoryRepository categories,
                      ProductRepository products, CatalogService catalog) {
        this.environment = environment;
        this.jdbc = jdbc;
        this.categories = categories;
        this.products = products;
        this.catalog = catalog;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (Arrays.stream(environment.getActiveProfiles()).anyMatch(profile -> !profile.equals("demo"))) {
            return;
        }
        String databaseUrl = jdbc.execute((ConnectionCallback<String>) connection -> connection.getMetaData().getURL());
        if (databaseUrl == null || !databaseUrl.startsWith("jdbc:h2:mem:")) {
            return;
        }

        long accessories = category("Demo Accessories", "demo-accessories");
        long desk = category("Demo Desk", "demo-desk");
        product("DEMO-CABLE", "Demo USB-C Cable", "299.00", accessories, 20);
        product("DEMO-STAND", "Demo Laptop Stand", "799.00", desk, 12);
        product("DEMO-NOTEBOOK", "Demo Grid Notebook", "149.00", desk, 30);
    }

    private long category(String name, String slug) {
        return categories.findBySlug(slug).map(Category::getId)
            .orElseGet(() -> catalog.createCategory(new CatalogService.CategoryInput(name, slug, null)).id());
    }

    private void product(String sku, String name, String price, long categoryId, int quantity) {
        if (!products.existsBySku(sku)) {
            catalog.create(new CatalogService.ProductInput(sku, name, "Fictitious product for local demos",
                new BigDecimal(price), categoryId, quantity, List.of()));
        }
    }
}
