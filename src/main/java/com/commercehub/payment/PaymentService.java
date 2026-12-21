package com.commercehub.payment;

import com.commercehub.common.ApiException;
import com.commercehub.order.*;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    public record Receipt(Long orderId,String providerReference,BigDecimal amount,String currency,String status,String refundReference){}
    private final PaymentGateway gateway;private final PaymentRepository payments;private final OrderService orders;
    PaymentService(@Qualifier("demoGateway")PaymentGateway gateway,PaymentRepository payments,OrderService orders){
        this.gateway=gateway;this.payments=payments;this.orders=orders;
    }
    @Transactional
    public Receipt pay(String email,Long id){
        var order=orders.locked(email,id);
        var existing=payments.findByOrderId(id);
        if(order.getState()==PurchaseOrder.State.PAID){
            return receipt(id,existing.orElseThrow(() -> ApiException.missing("Payment")),order.getState().name());
        }
        if(order.getState()!=PurchaseOrder.State.PENDING_PAYMENT)throw ApiException.conflict("Order is not awaiting payment");
        if(existing.isPresent())throw ApiException.conflict("Payment already exists for this order");
        var auth=gateway.authorize("order:"+id,order.getTotal());
        if(order.getTotal().compareTo(auth.amount())!=0||!"INR".equals(auth.currency()))throw ApiException.conflict("Payment amount mismatch");
        var p=payments.save(new Payment(order,auth));order.transition(PurchaseOrder.State.PAID);
        return receipt(id,p,order.getState().name());
    }
    @Transactional
    public Receipt refund(String email,Long id){
        var order=orders.locked(email,id);
        var p=payments.findByOrderId(id).orElseThrow(()->ApiException.missing("Payment"));
        if(order.getState()==PurchaseOrder.State.REFUNDED)return receipt(id,p,order.getState().name());
        if(order.getState()!=PurchaseOrder.State.PAID)throw ApiException.conflict("Only paid orders may be refunded");
        p.refund(gateway.refund("refund:"+id,p.getProviderReference(),p.getAmount()));
        orders.restore(order);order.transition(PurchaseOrder.State.REFUNDED);return receipt(id,p,order.getState().name());
    }
    private Receipt receipt(Long id,Payment p,String status){return new Receipt(id,p.getProviderReference(),p.getAmount(),p.getCurrency(),status,p.getRefundReference());}
}
