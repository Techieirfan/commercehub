package com.commercehub.catalog;

import com.commercehub.common.BaseEntity;
import jakarta.persistence.*;

@Entity @Table(name="product_images")
public class ProductImage extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") private Product product;
    @Column(nullable=false,length=1024) private String url;
    protected ProductImage(){}
    public ProductImage(Product product,String url){this.product=product;this.url=url;}
    public String getUrl(){return url;}
}
