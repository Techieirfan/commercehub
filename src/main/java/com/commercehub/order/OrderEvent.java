package com.commercehub.order;
import com.commercehub.common.BaseEntity;
import jakarta.persistence.*;

@Entity @Table(name="order_events")
public class OrderEvent extends BaseEntity{
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id") private PurchaseOrder order;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private PurchaseOrder.State state;
    protected OrderEvent(){}
    OrderEvent(PurchaseOrder order,PurchaseOrder.State state){this.order=order;this.state=state;}
    public PurchaseOrder.State getState(){return state;}
}
