package com.commercehub.order;

import com.commercehub.catalog.Product;
import com.commercehub.common.BaseEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity @Table(name="order_items")
public class OrderItem extends BaseEntity{
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id") private PurchaseOrder order;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") private Product product;
    @Column(nullable=false) private int quantity;
    @Column(nullable=false,precision=14,scale=2) private BigDecimal unitPrice;
    @Column(nullable=false,length=160) private String productName;
    protected OrderItem(){}
    OrderItem(PurchaseOrder order,Product product,int quantity){
        this.order=order;this.product=product;this.quantity=quantity;this.unitPrice=product.getPrice();this.productName=product.getName();
    }
    public Product getProduct(){return product;}
    public int getQuantity(){return quantity;}
    public BigDecimal getUnitPrice(){return unitPrice;}
    public String getProductName(){return productName;}
    public BigDecimal lineTotal(){return unitPrice.multiply(BigDecimal.valueOf(quantity));}
}
