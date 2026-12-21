package com.commercehub;

import com.commercehub.catalog.DemoCatalogSeeder;
import com.commercehub.catalog.CatalogService;
import com.commercehub.catalog.InventoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("demo")
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:commercehub-demo-test;MODE=MySQL")
@AutoConfigureMockMvc
class DemoCatalogTest {
    @Autowired MockMvc mvc;
    @Autowired DemoCatalogSeeder seeder;
    @Autowired InventoryRepository inventory;
    @Autowired CatalogService catalog;

    @Test
    void seedIsVisibleAndRepeatingItPreservesStock() throws Exception {
        mvc.perform(get("/api/products"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.results.length()").value(3))
            .andExpect(jsonPath("$.results[0].sku").value("DEMO-NOTEBOOK"));
        long id = catalog.search("DEMO-CABLE", null, 0, 10, "name", "asc").results().get(0).id();
        assertThat(inventory.findByProductId(id).orElseThrow().getQuantity()).isEqualTo(20);
        catalog.restock(id, 2);
        seeder.run(new DefaultApplicationArguments());
        mvc.perform(get("/api/products")).andExpect(jsonPath("$.results.length()").value(3));
        assertThat(inventory.findByProductId(id).orElseThrow().getQuantity()).isEqualTo(22);
    }
}
