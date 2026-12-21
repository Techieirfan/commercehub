package com.commercehub.payment;

import com.commercehub.common.BaseEntity;
import com.commercehub.order.PurchaseOrder;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity @Table(name="payments")
public class Payment extends BaseEntity{
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",unique=true) private PurchaseOrder order;
    @Column(nullable=false,unique=true,length=120) private String providerReference;
    @Column(nullable=false,precision=14,scale=2) private BigDecimal amount;
    @Column(nullable=false,length=3) private String currency;
    private String refundReference;
    protected Payment(){}
    public Payment(PurchaseOrder order,PaymentGateway.Authorization auth){
        this.order=order;this.providerReference=auth.providerReference();this.amount=auth.amount();this.currency=auth.currency();
    }
    public void refund(String reference){refundReference=reference;}
    public String getProviderReference(){return providerReference;}
    public String getRefundReference(){return refundReference;}
    public BigDecimal getAmount(){return amount;}
    public String getCurrency(){return currency;}
}
