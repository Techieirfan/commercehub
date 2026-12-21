package com.commercehub.catalog;

import com.commercehub.common.*;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {
    public record CategoryInput(@NotBlank @Size(max=120) String name,@NotBlank @Pattern(regexp="[a-z0-9-]{1,120}") String slug,Long parentId){}
    public record CategoryView(Long id,String name,String slug,Long parentId){}
    public record ProductInput(@NotBlank @Size(max=80) String sku,@NotBlank @Size(max=160) String name,
            @Size(max=1200) String description,@NotNull @DecimalMin("0.01") @Digits(integer=12,fraction=2) BigDecimal price,
            @NotNull Long categoryId,@Min(0) int quantity,List<@NotBlank @Size(max=1024) String> imageUrls){}
    public record ProductView(Long id,String sku,String name,String description,BigDecimal price,String category,List<String> images) implements Serializable{}
    public record ProductPage(List<ProductView> results,int page,int size,boolean hasNext){}
    private final ProductRepository products;private final CategoryRepository categories;private final InventoryRepository stock;
    public CatalogService(ProductRepository products,CategoryRepository categories,InventoryRepository stock){this.products=products;this.categories=categories;this.stock=stock;}
    @Transactional
    public CategoryView createCategory(CategoryInput input){
        Category parent=input.parentId()==null?null:categories.findById(input.parentId()).orElseThrow(()->ApiException.missing("Parent category"));
        return categoryView(categories.save(new Category(input.name(),input.slug(),parent)));
    }
    @Transactional(readOnly=true)
    public List<CategoryView> categories(){return categories.findAll().stream().map(this::categoryView).toList();}
    private CategoryView categoryView(Category c){return new CategoryView(c.getId(),c.getName(),c.getSlug(),c.getParent()==null?null:c.getParent().getId());}
    @Transactional
    public ProductView create(ProductInput input){
        Category c=categories.findById(input.categoryId()).orElseThrow(()->ApiException.missing("Category"));
        Product p=new Product(input.sku(),input.name(),input.description(),input.price(),c);
        p.replaceImages(input.imageUrls()==null?List.of():input.imageUrls());
        p=products.save(p);stock.save(new Inventory(p,input.quantity()));return view(p);
    }
    @Transactional(readOnly=true)
    @Cacheable(value="product-details",key="#id")
    public ProductView get(Long id){return view(products.findByIdAndActiveTrue(id).orElseThrow(()->ApiException.missing("Product")));}
    @Transactional(readOnly=true)
    public ProductView uncached(Long id){return view(products.findByIdAndActiveTrue(id).orElseThrow(()->ApiException.missing("Product")));}
    @Transactional(readOnly=true)
    public ProductPage search(String q,String category,int page,int size,String sort,String direction){
        Pageable pageable=Paging.page(page,size,sort,direction,Set.of("id","name","price","createdAt"));
        Slice<Product> matches=products.search(q==null?"":q,category,pageable);
        return new ProductPage(matches.getContent().stream().map(this::view).toList(),page,size,matches.hasNext());
    }
    @Transactional @CacheEvict(value="product-details",key="#id")
    public void archive(Long id){
        // Serialize with order reservation to prevent an archived product being reserved concurrently.
        Inventory i=stock.lockProduct(id).orElseThrow(()->ApiException.missing("Product"));
        i.getProduct().archive();
    }
    @Transactional
    public int restock(Long id,int count){
        if(count<=0)throw ApiException.invalid("Restock quantity must be positive");
        Inventory i=stock.lockProduct(id).orElseThrow(()->ApiException.missing("Product"));i.restore(count);return i.getQuantity();
    }
    private ProductView view(Product p){return new ProductView(p.getId(),p.getSku(),p.getName(),p.getDescription(),p.getPrice(),p.getCategory().getSlug(),p.getImages().stream().map(ProductImage::getUrl).toList());}
}
