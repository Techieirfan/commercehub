package com.commercehub;

import com.commercehub.auth.AuthService;
import com.commercehub.catalog.*;
import com.commercehub.common.ApiException;
import com.commercehub.order.OrderService;
import com.commercehub.payment.PaymentService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class CommerceHubIntegrationTest {
    @Autowired AuthService auth;
    @Autowired CatalogService catalog;
    @Autowired OrderService orders;
    @Autowired PaymentService payments;
    @Autowired InventoryRepository inventory;
    @Autowired CacheManager caches;

    private String email;
    private Long product;
    @BeforeEach void seed(){
        String id=UUID.randomUUID().toString();
        email=id+"@example.invalid";
        auth.signup(new AuthService.Signup(email,"Test Customer","strong-test-password"));
        var category=catalog.createCategory(new CatalogService.CategoryInput("Accessories","accessories-"+id,null));
        var created=catalog.create(new CatalogService.ProductInput("SKU-"+id,"Example headphones","Demo",
            new BigDecimal("499.00"),category.id(),5,List.of()));
        product=created.id();
    }

    @Test void loginLogoutAndInvalidPassword(){
        assertThatThrownBy(()->auth.login(new AuthService.Login(email,"incorrect-password"))).isInstanceOf(ApiException.class);
        var token=auth.login(new AuthService.Login(email,"strong-test-password"));
        assertThat(auth.verify(token.token()).getSubject()).isEqualTo(email);
        auth.logout(token.token());
        assertThatThrownBy(()->auth.verify(token.token())).isInstanceOf(io.jsonwebtoken.JwtException.class);
    }

    @Test void checkoutRetryPaymentRefundAndStockRestoration(){
        var cart=new OrderService.Checkout(List.of(new OrderService.LineInput(product,2)));
        var first=orders.checkout(email,"key-1",cart);
        assertThat(first.total()).isEqualByComparingTo("998.00");
        assertThat(orders.checkout(email,"key-1",cart).id()).isEqualTo(first.id());
        assertThat(inventory.findByProductId(product).orElseThrow().getQuantity()).isEqualTo(3);
        assertThat(payments.pay(email,first.id()).status()).isEqualTo("PAID");
        var receipt=payments.refund(email,first.id());
        assertThat(receipt.status()).isEqualTo("REFUNDED");
        assertThat(payments.refund(email,first.id()).refundReference()).isEqualTo(receipt.refundReference());
        assertThatThrownBy(() -> payments.pay(email,first.id()))
            .isInstanceOfSatisfying(ApiException.class,
                error -> assertThat(error.status()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(inventory.findByProductId(product).orElseThrow().getQuantity()).isEqualTo(5);
        assertThat(orders.get(email,first.id()).history()).extracting(OrderService.Event::state)
            .containsExactly("PENDING_PAYMENT","PAID","REFUNDED");
    }

    @Test void restockRejectsInventoryOverflow(){
        assertThatThrownBy(() -> catalog.restock(product,Integer.MAX_VALUE))
            .isInstanceOfSatisfying(ApiException.class,
                error -> assertThat(error.status()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(inventory.findByProductId(product).orElseThrow().getQuantity()).isEqualTo(5);
    }

    @Test void shortageRollsBackAndCancellationRestoresStockOnce(){
        assertThatThrownBy(()->orders.checkout(email,"too-many",new OrderService.Checkout(List.of(new OrderService.LineInput(product,6)))))
            .isInstanceOf(ApiException.class);
        assertThat(inventory.findByProductId(product).orElseThrow().getQuantity()).isEqualTo(5);
        var order=orders.checkout(email,"key-2",new OrderService.Checkout(List.of(new OrderService.LineInput(product,4))));
        assertThat(orders.cancel(email,order.id()).state()).isEqualTo("CANCELLED");
        orders.cancel(email,order.id());
        assertThat(inventory.findByProductId(product).orElseThrow().getQuantity()).isEqualTo(5);
    }

    @Test void cacheHitArchiveEvictionAndSearch(){
        assertThat(catalog.get(product).name()).isEqualTo("Example headphones");
        assertThat(caches.getCache("product-details").get(product)).isNotNull();
        assertThat(catalog.search("headphones",null,0,10,"price","desc").results()).isNotEmpty();
        catalog.archive(product);
        assertThat(caches.getCache("product-details").get(product)).isNull();
        assertThatThrownBy(()->catalog.get(product)).isInstanceOf(ApiException.class);
    }

    @Test void accountsCannotReadEachOthersOrders(){
        var order=orders.checkout(email,"one",new OrderService.Checkout(List.of(new OrderService.LineInput(product,1))));
        var other=UUID.randomUUID()+"@example.invalid";
        auth.signup(new AuthService.Signup(other,"Second Customer","another-test-password"));
        assertThatThrownBy(()->orders.get(other,order.id())).isInstanceOf(ApiException.class);
    }

    @Test void competingCustomersCannotOversellInventory() throws Exception {
        String other = UUID.randomUUID() + "@example.invalid";
        auth.signup(new AuthService.Signup(other, "Second Customer", "another-test-password"));
        var checkout = new OrderService.Checkout(List.of(new OrderService.LineInput(product, 4)));

        var outcomes = race(
            () -> checkoutStatus(email, checkout),
            () -> checkoutStatus(other, checkout)
        );

        assertThat(outcomes).containsExactlyInAnyOrder(HttpStatus.CREATED, HttpStatus.CONFLICT);
        assertThat(inventory.findByProductId(product).orElseThrow().getQuantity()).isEqualTo(1);
        assertThat(orders.list(email, 0, 10).getTotalElements()
            + orders.list(other, 0, 10).getTotalElements()).isEqualTo(1);
    }

    @Test void simultaneousRetriesReserveStockOnce() throws Exception {
        var checkout = new OrderService.Checkout(List.of(new OrderService.LineInput(product, 4)));
        var ids = race(
            () -> orders.checkout(email, "shared-key", checkout).id(),
            () -> orders.checkout(email, "shared-key", checkout).id()
        );

        assertThat(ids.get(0)).isNotNull().isEqualTo(ids.get(1));
        assertThat(orders.list(email, 0, 10).getTotalElements()).isEqualTo(1);
        assertThat(inventory.findByProductId(product).orElseThrow().getQuantity()).isEqualTo(1);
    }

    @Test void expiryRestoresStockOnceAndPreventsPayment() {
        var checkout = new OrderService.Checkout(List.of(new OrderService.LineInput(product, 3)));
        var order = orders.checkout(email, "expires", checkout);
        assertThat(orders.expireIfDue(order.id(), order.createdAt().minusSeconds(1))).isFalse();
        assertThat(orders.expireIfDue(order.id(), order.createdAt().plusSeconds(1))).isTrue();
        assertThat(orders.expireIfDue(order.id(), order.createdAt().plusSeconds(1))).isFalse();
        assertThat(inventory.findByProductId(product).orElseThrow().getQuantity()).isEqualTo(5);
        assertThat(orders.get(email, order.id()).history()).extracting(OrderService.Event::state)
            .containsExactly("PENDING_PAYMENT", "EXPIRED");
        assertThatThrownBy(() -> payments.pay(email, order.id())).isInstanceOfSatisfying(
            ApiException.class, error -> assertThat(error.status()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test void paidOrderIsExcludedFromExpiry() {
        var checkout = new OrderService.Checkout(List.of(new OrderService.LineInput(product, 3)));
        var order = orders.checkout(email, "paid", checkout);
        payments.pay(email, order.id());
        assertThat(orders.expireIfDue(order.id(), order.createdAt().plusSeconds(1))).isFalse();
        assertThat(inventory.findByProductId(product).orElseThrow().getQuantity()).isEqualTo(2);
        assertThat(orders.get(email, order.id()).state()).isEqualTo("PAID");
    }

    private HttpStatus checkoutStatus(String customer, OrderService.Checkout checkout) {
        try {
            orders.checkout(customer, "competing-checkout", checkout);
            return HttpStatus.CREATED;
        } catch (ApiException exception) {
            return exception.status();
        }
    }

    private static <T> List<T> race(Supplier<T> first, Supplier<T> second) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try {
            var firstResult = pool.submit(() -> runTogether(ready, start, first));
            var secondResult = pool.submit(() -> runTogether(ready, start, second));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            return List.of(firstResult.get(10, TimeUnit.SECONDS), secondResult.get(10, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    private static <T> T runTogether(CountDownLatch ready, CountDownLatch start, Supplier<T> action)
        throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Checkout did not start");
        return action.get();
    }
}
