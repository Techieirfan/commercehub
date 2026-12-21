package com.commercehub.order;

import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class OrderExpiryJob {
    private static final Logger LOG = LoggerFactory.getLogger(OrderExpiryJob.class);
    private static final PageRequest BATCH = PageRequest.of(0, 100);
    private final OrderRepository repository;
    private final OrderService orders;
    private final Duration timeout;

    OrderExpiryJob(OrderRepository repository, OrderService orders,
                   @Value("${app.orders.payment-timeout:PT30M}") Duration timeout) {
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("Order payment timeout must be positive");
        }
        this.repository = repository;
        this.orders = orders;
        this.timeout = timeout;
    }

    @Scheduled(fixedDelayString = "${app.orders.expiry-check-interval:PT1M}",
               initialDelayString = "${app.orders.expiry-check-interval:PT1M}")
    void expireAbandonedOrders() {
        Instant cutoff = Instant.now().minus(timeout);
        for (Long id : repository.findExpiryCandidates(PurchaseOrder.State.PENDING_PAYMENT, cutoff, BATCH)) {
            try {
                orders.expireIfDue(id, cutoff);
            } catch (RuntimeException exception) {
                LOG.warn("Could not expire order {}", id, exception);
            }
        }
    }
}
