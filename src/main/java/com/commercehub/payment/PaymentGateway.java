package com.commercehub.payment;

import java.math.BigDecimal;

/** Implement this interface with a sandbox payment provider in a separate integration milestone. */
public interface PaymentGateway{
    record Authorization(String providerReference, BigDecimal amount, String currency){}
    Authorization authorize(String idempotencyKey,BigDecimal amount);
    String refund(String idempotencyKey,String providerReference,BigDecimal amount);
}
