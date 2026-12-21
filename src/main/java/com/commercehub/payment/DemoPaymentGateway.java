package com.commercehub.payment;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/** Deterministic local demonstration. Does not transfer money or contact a provider. */
@Component("demoGateway") @Primary
public class DemoPaymentGateway implements PaymentGateway{
    private String ref(String prefix,String key){return prefix+UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));}
    public Authorization authorize(String idempotencyKey,BigDecimal amount){return new Authorization(ref("demo_pay_",idempotencyKey),amount,"INR");}
    public String refund(String idempotencyKey,String providerReference,BigDecimal amount){return ref("demo_ref_",idempotencyKey+providerReference);}
}
