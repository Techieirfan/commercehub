package com.commercehub.catalog;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
public interface ProductRepository extends JpaRepository<Product,Long>{
    boolean existsBySku(String sku);
    @EntityGraph(attributePaths={"category","images"})
    Optional<Product> findByIdAndActiveTrue(Long id);
    @Query("""
        select p from Product p join fetch p.category c
        where p.active=true and (:category is null or c.slug=:category)
        and (:q='' or lower(p.name) like lower(concat('%',:q,'%'))
             or lower(p.sku) like lower(concat('%',:q,'%')))
        """)
    Slice<Product> search(@Param("q")String q,@Param("category")String category,Pageable pageable);
}
