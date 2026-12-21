package com.commercehub.order;

import com.commercehub.auth.Account;
import com.commercehub.catalog.Product;
import com.commercehub.common.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.*;

@Entity
@Table(name="purchase_orders",uniqueConstraints=@UniqueConstraint(name="uq_order_request",columnNames={"customer_id","request_key"}),
    indexes={@Index(name="ix_order_customer_created",columnList="customer_id,created_at"),
        @Index(name="ix_order_state_created",columnList="state,created_at,id")})
public class PurchaseOrder extends BaseEntity {
    public enum State { PENDING_PAYMENT, PAID, CANCELLED, REFUNDED, EXPIRED }
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="customer_id") private Account customer;
    @Column(name="request_key",nullable=false,length=100,updatable=false) private String requestKey;
    @Column(nullable=false,length=64,updatable=false) private String requestFingerprint;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private State state=State.PENDING_PAYMENT;
    @Column(nullable=false,precision=14,scale=2) private BigDecimal total=BigDecimal.ZERO;
    @OneToMany(mappedBy="order",cascade=CascadeType.ALL) @OrderBy("id asc") private List<OrderItem> items=new ArrayList<>();
    @OneToMany(mappedBy="order",cascade=CascadeType.ALL) @OrderBy("id asc") private List<OrderEvent> history=new ArrayList<>();
    @Version private long version;
    protected PurchaseOrder(){}
    public PurchaseOrder(Account customer,String requestKey,String fingerprint){
        this.customer=customer;this.requestKey=requestKey;this.requestFingerprint=fingerprint;history.add(new OrderEvent(this,state));
    }
    public void addItem(Product product,int quantity){
        var item=new OrderItem(this,product,quantity);
        items.add(item);total=total.add(item.lineTotal());
    }
    public void transition(State target){
        boolean permitted=switch(state){
            case PENDING_PAYMENT -> target==State.PAID||target==State.CANCELLED||target==State.EXPIRED;
            case PAID -> target==State.REFUNDED;
            case CANCELLED,REFUNDED,EXPIRED -> false;
        };
        if(!permitted)throw ApiException.conflict("Invalid order transition: "+state+" to "+target);
        state=target;history.add(new OrderEvent(this,state));
    }
    public Account getCustomer(){return customer;}
    public State getState(){return state;}
    public BigDecimal getTotal(){return total;}
    public List<OrderItem> getItems(){return items;}
    public List<OrderEvent> getHistory(){return history;}
    public String getRequestFingerprint(){return requestFingerprint;}
}
