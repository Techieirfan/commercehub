package com.commercehub.catalog;

import com.commercehub.common.BaseEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.util.*;

@Entity
@Table(name="categories",uniqueConstraints=@UniqueConstraint(name="uq_category_slug",columnNames="slug"))
public class Category extends BaseEntity {
    @Column(nullable=false,length=120) private String name;
    @Column(nullable=false,length=120) private String slug;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="parent_id") private Category parent;
    @OneToMany(mappedBy="parent") @BatchSize(size=3) private List<Category> children=new ArrayList<>();
    protected Category(){}
    public Category(String name,String slug,Category parent){this.name=name;this.slug=slug;this.parent=parent;}
    public String getName(){return name;}
    public String getSlug(){return slug;}
    public Category getParent(){return parent;}
    public List<Category> getChildren(){return children;}
}
