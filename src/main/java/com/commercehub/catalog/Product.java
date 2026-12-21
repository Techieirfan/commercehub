package com.commercehub.catalog;

import com.commercehub.common.BaseEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.math.BigDecimal;
import java.util.*;

@Entity
@Table(name="products",indexes=@Index(name="ix_product_category_price",columnList="category_id,price"),uniqueConstraints=@UniqueConstraint(name="uq_product_sku",columnNames="sku"))
public class Product extends BaseEntity {
    @Column(nullable=false,length=80) private String sku;
    @Column(nullable=false,length=160) private String name;
    @Column(length=1200) private String description;
    @Column(nullable=false,precision=14,scale=2) private BigDecimal price;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="category_id") private Category category;
    @OneToMany(mappedBy="product",cascade=CascadeType.ALL,orphanRemoval=true) @BatchSize(size=3)
    private List<ProductImage> images=new ArrayList<>();
    @Column(nullable=false) private boolean active=true;
    protected Product(){}
    public Product(String sku,String name,String description,BigDecimal price,Category category){
        this.sku=sku;this.name=name;this.description=description;this.price=price;this.category=category;
    }
    public void replaceImages(List<String> urls){images.clear();urls.forEach(u->images.add(new ProductImage(this,u)));}
    public void archive(){active=false;}
    public String getSku(){return sku;}
    public String getName(){return name;}
    public String getDescription(){return description;}
    public BigDecimal getPrice(){return price;}
    public Category getCategory(){return category;}
    public List<ProductImage> getImages(){return images;}
    public boolean isActive(){return active;}
}
