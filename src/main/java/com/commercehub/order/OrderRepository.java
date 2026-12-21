package com.commercehub.order;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface OrderRepository extends JpaRepository<PurchaseOrder,Long>, JpaSpecificationExecutor<PurchaseOrder>{
    Optional<PurchaseOrder> findByCustomerEmailAndRequestKey(String email,String requestKey);
    Optional<PurchaseOrder> findByIdAndCustomerEmail(Long id,String email);
    Page<PurchaseOrder> findByCustomerEmail(String email,Pageable page);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PurchaseOrder o where o.id=:id and o.customer.email=:email")
    Optional<PurchaseOrder> lockOwnedOrder(@Param("id")Long id,@Param("email")String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PurchaseOrder o where o.id = :id")
    Optional<PurchaseOrder> lockOrder(@Param("id") Long id);

    @Query("select o.id from PurchaseOrder o where o.state = :state and o.createdAt <= :cutoff order by o.createdAt, o.id")
    List<Long> findExpiryCandidates(@Param("state") PurchaseOrder.State state,
        @Param("cutoff") Instant cutoff, Pageable limit);
}
