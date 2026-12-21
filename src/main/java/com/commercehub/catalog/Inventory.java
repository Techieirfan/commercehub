package com.commercehub.catalog;

import com.commercehub.common.*;
import jakarta.persistence.*;

@Entity @Table(name="inventory")
public class Inventory extends BaseEntity {
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",unique=true) private Product product;
    @Column(nullable=false) private int quantity;
    @Version private long version;
    protected Inventory(){}
    public Inventory(Product product,int quantity){this.product=product;this.quantity=quantity;}
    public Product getProduct(){return product;}
    public int getQuantity(){return quantity;}
    public void reserve(int count){
        if(count<=0)throw ApiException.invalid("Quantity must be positive");
        if(count>quantity)throw ApiException.conflict("Insufficient stock for "+product.getSku());
        quantity-=count;
    }
    public void restore(int count){
        if(count<0)throw ApiException.invalid("Restock quantity must be positive");
        if(count>Integer.MAX_VALUE-quantity)throw ApiException.conflict("Restock would exceed inventory quantity limit");
        quantity+=count;
    }
}
