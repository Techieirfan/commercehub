package com.commercehub.cart;
import java.util.*;
import org.springframework.data.jpa.repository.*;
interface CartRepository extends JpaRepository<CartLine,Long>{
    @EntityGraph(attributePaths={"product"})
    List<CartLine> findByAccountEmailOrderByIdAsc(String email);
    Optional<CartLine> findByAccountEmailAndProductId(String email,Long productId);
}
