package com.commercehub.order;

import com.commercehub.auth.*;
import com.commercehub.catalog.*;
import com.commercehub.common.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService{
    public record LineInput(@NotNull Long productId,@Min(1) @Max(1000) int quantity){}
    public record Checkout(@NotEmpty @Size(max=100) List<@Valid LineInput> items){}
    public record Line(Long productId,String name,int quantity,BigDecimal unitPrice,BigDecimal total){}
    public record Event(String state,Instant timestamp){}
    public record View(Long id,String state,BigDecimal total,Instant createdAt,List<Line> items,List<Event> history){}
    private final OrderRepository orders;private final InventoryRepository stock;private final AccountRepository accounts;
    public OrderService(OrderRepository orders,InventoryRepository stock,AccountRepository accounts){this.orders=orders;this.stock=stock;this.accounts=accounts;}
    @Transactional
    public View checkout(String email,String key,Checkout input){
        if(key==null||key.isBlank()||key.length()>100)throw ApiException.invalid("Idempotency-Key is required (maximum 100 characters)");
        TreeMap<Long,Integer> quantities=new TreeMap<>();
        for(LineInput line:input.items()) {
            if(line.productId()==null||line.quantity()<=0)throw ApiException.invalid("Invalid line");
            quantities.merge(line.productId(),line.quantity(),Math::addExact);
        }
        String fingerprint=fingerprint(quantities);
        Account account=accounts.lockByEmail(email).orElseThrow(()->ApiException.missing("Account"));
        var existing=orders.findByCustomerEmailAndRequestKey(email,key);
        if(existing.isPresent()){
            if(!existing.get().getRequestFingerprint().equals(fingerprint))throw ApiException.conflict("Idempotency key was used with another cart");
            return view(existing.get());
        }
        var order=new PurchaseOrder(account,key,fingerprint);
        // TreeMap gives all concurrent checkouts the same lock order.
        quantities.forEach((id,count)->{
            Inventory i=stock.lockProduct(id).orElseThrow(()->ApiException.missing("Inventory"));
            if(!i.getProduct().isActive())throw ApiException.missing("Active product");
            i.reserve(count);order.addItem(i.getProduct(),count);
        });
        return view(orders.save(order));
    }
    @Transactional
    public View cancel(String email,Long id){
        PurchaseOrder order=locked(email,id);
        if(order.getState()==PurchaseOrder.State.CANCELLED)return view(order);
        if(order.getState()!=PurchaseOrder.State.PENDING_PAYMENT)throw ApiException.conflict("Only unpaid orders can be cancelled");
        restore(order);order.transition(PurchaseOrder.State.CANCELLED);return view(order);
    }
    @Transactional
    public boolean expireIfDue(Long id, Instant cutoff) {
        PurchaseOrder order = orders.lockOrder(id).orElse(null);
        if (order == null || order.getState() != PurchaseOrder.State.PENDING_PAYMENT
                || order.getCreatedAt().isAfter(cutoff)) {
            return false;
        }
        restore(order);
        order.transition(PurchaseOrder.State.EXPIRED);
        return true;
    }
    @Transactional(readOnly=true)
    public View get(String email,Long id){return view(orders.findByIdAndCustomerEmail(id,email).orElseThrow(()->ApiException.missing("Order")));}
    @Transactional(readOnly=true)
    public Page<View> list(String email,int page,int size){
        return orders.findByCustomerEmail(email,Paging.page(page,size,"createdAt","desc",Set.of("createdAt"))).map(this::view);
    }
    @Transactional(readOnly = true)
    public Page<View> list(String email, int page, int size, PurchaseOrder.State state,
                           Instant from, Instant before) {
        if (from != null && before != null && !from.isBefore(before)) {
            throw ApiException.invalid("from must be earlier than before");
        }
        if (state == null && from == null && before == null) {
            return list(email, page, size);
        }
        Specification<PurchaseOrder> filter = (root, query, cb) ->
            cb.equal(root.get("customer").get("email"), email);
        if (state != null) filter = filter.and((root, query, cb) -> cb.equal(root.get("state"), state));
        if (from != null) filter = filter.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), from));
        if (before != null) filter = filter.and((root, query, cb) -> cb.lessThan(root.get("createdAt"), before));
        return orders.findAll(filter, Paging.page(page, size, "createdAt", "desc", Set.of("createdAt")))
            .map(this::view);
    }
    public PurchaseOrder locked(String email,Long id){return orders.lockOwnedOrder(id,email).orElseThrow(()->ApiException.missing("Order"));}
    public void restore(PurchaseOrder order){
        TreeMap<Long,Integer> quantities=new TreeMap<>();
        order.getItems().forEach(line->quantities.merge(line.getProduct().getId(),line.getQuantity(),Math::addExact));
        quantities.forEach((id,count)->stock.lockProduct(id).orElseThrow(()->ApiException.missing("Inventory")).restore(count));
    }
    private static String fingerprint(Map<Long,Integer> quantities){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(quantities.toString().getBytes(StandardCharsets.UTF_8)));}
        catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    public View view(PurchaseOrder o){
        return new View(o.getId(),o.getState().name(),o.getTotal(),o.getCreatedAt(),
            o.getItems().stream().map(i->new Line(i.getProduct().getId(),i.getProductName(),i.getQuantity(),i.getUnitPrice(),i.lineTotal())).toList(),
            o.getHistory().stream().map(e->new Event(e.getState().name(),e.getCreatedAt())).toList());
    }
}
