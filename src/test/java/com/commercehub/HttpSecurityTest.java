package com.commercehub;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import com.commercehub.catalog.CatalogService;
import com.commercehub.auth.AuthService;
import com.commercehub.order.OrderService;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc
class HttpSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired CatalogService catalog;
    @Autowired AuthService auth;
    @Autowired OrderService orders;

    @Test void orderHistoryFiltersByStateAndTimeWithinTheAuthenticatedAccount() throws Exception {
        String slug = "orders-" + UUID.randomUUID();
        String email = slug + "@example.invalid";
        String other = "other-" + email;
        String password = "local-order-test-password";
        auth.signup(new AuthService.Signup(email, "Customer", password));
        auth.signup(new AuthService.Signup(other, "Other customer", password));
        long category = catalog.createCategory(new CatalogService.CategoryInput("Orders", slug, null)).id();
        long product = catalog.create(new CatalogService.ProductInput(slug, "Order fixture", "",
            BigDecimal.TEN, category, 5, List.of())).id();
        var checkout = new OrderService.Checkout(List.of(new OrderService.LineInput(product, 1)));
        var pending = orders.checkout(email, "pending", checkout);
        var cancelled = orders.checkout(email, "cancelled", checkout);
        orders.cancel(email, cancelled.id());
        orders.checkout(other, "pending", checkout);
        String authorization = "Bearer " + auth.login(new AuthService.Login(email, password)).token();
        String from = pending.createdAt().minusSeconds(1).toString();
        String before = Instant.now().plusSeconds(1).toString();
        mvc.perform(get("/api/orders").header("Authorization", authorization)
                .param("state", "PENDING_PAYMENT").param("from", from).param("before", before))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].id").value(pending.id()));
        mvc.perform(get("/api/orders").header("Authorization", authorization)
                .param("before", from))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/orders").header("Authorization", authorization)
                .param("from", before).param("before", from))
            .andExpect(status().isBadRequest());
    }

    @Test void profileUpdateRequiresAuthenticationAndPersistsOnlyTheCallersName() throws Exception {
        String email = UUID.randomUUID() + "@example.invalid";
        String otherEmail = UUID.randomUUID() + "@example.invalid";
        String password = "local-profile-test-password";
        auth.signup(new AuthService.Signup(email, "Original name", password));
        auth.signup(new AuthService.Signup(otherEmail, "Other account", password));
        String authorization = "Bearer " + auth.login(new AuthService.Login(email, password)).token();

        mvc.perform(patch("/api/auth/me").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Updated name\"}"))
            .andExpect(status().isUnauthorized());
        mvc.perform(patch("/api/auth/me").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/auth/me").header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\" Updated name \",\"email\":\"" + otherEmail + "\",\"role\":\"ADMIN\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Updated name"))
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.role").value("CUSTOMER"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(get("/api/auth/me").header("Authorization", authorization))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Updated name"));
        org.assertj.core.api.Assertions.assertThat(auth.profile(otherEmail).name()).isEqualTo("Other account");
    }

    @Test void catalogSortsByPriceThenNameAcrossPages() throws Exception {
        String slug = "sort-" + UUID.randomUUID();
        long categoryId = catalog.createCategory(new CatalogService.CategoryInput("Sorting", slug, null)).id();
        createProduct(categoryId, slug, "Alpha", "20.00");
        createProduct(categoryId, slug, "Zulu", "20.00");
        createProduct(categoryId, slug, "Middle", "10.00");
        mvc.perform(get("/api/products").param("category", slug).param("size", "2")
                .param("sort", "price,name").param("direction", "desc,asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.results[0].name").value("Alpha"))
            .andExpect(jsonPath("$.results[1].name").value("Zulu"))
            .andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get("/api/products").param("category", slug).param("size", "2").param("page", "1")
                .param("sort", "price,name").param("direction", "desc,asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.results[0].name").value("Middle"))
            .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test void catalogRejectsInvalidSortSpecifications() throws Exception {
        mvc.perform(get("/api/products").param("sort", "price,name").param("direction", "asc,desc,asc"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/products").param("sort", "price,price"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/products").param("sort", "price,unknown"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/products").param("sort", "price,name").param("direction", "asc,sideways"))
            .andExpect(status().isBadRequest());
    }

    private void createProduct(long categoryId, String slug, String name, String price) {
        catalog.create(new CatalogService.ProductInput(slug + "-" + name, name, "Sort fixture",
            new BigDecimal(price), categoryId, 1, List.of()));
    }
    @Test void publicCatalogProtectedCheckoutAndValidation()throws Exception{
        mvc.perform(get("/api/products")).andExpect(status().isOk());
        mvc.perform(get("/api/cart")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"broken\",\"name\":\"\",\"password\":\"short\"}"))
            .andExpect(status().isBadRequest());
    }
}
