package com.commercehub.cart;

import com.commercehub.auth.Account;
import com.commercehub.catalog.Product;
import com.commercehub.common.BaseEntity;
import jakarta.persistence.*;

@Entity @Table(name="cart_lines",uniqueConstraints=@UniqueConstraint(name="uq_cart_product",columnNames={"account_id","product_id"}))
class CartLine extends BaseEntity{
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="account_id") private Account account;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") private Product product;
    @Column(nullable=false) private int quantity;
    protected CartLine(){}
    CartLine(Account account,Product product,int quantity){this.account=account;this.product=product;this.quantity=quantity;}
    Product getProduct(){return product;} int getQuantity(){return quantity;}
    void setQuantity(int quantity){this.quantity=quantity;}
}
