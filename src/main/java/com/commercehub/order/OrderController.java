package com.commercehub.order;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/orders")
public class OrderController{
    private final OrderService orders;
    OrderController(OrderService orders){this.orders=orders;}
    @PostMapping public OrderService.View create(Principal user,@RequestHeader("Idempotency-Key")String key,@Valid @RequestBody OrderService.Checkout input){return orders.checkout(user.getName(),key,input);}
    @GetMapping("/{id}") public OrderService.View get(Principal user,@PathVariable Long id){return orders.get(user.getName(),id);}
    @GetMapping
    public Page<OrderService.View> list(Principal user, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) PurchaseOrder.State state,
            @RequestParam(required = false) Instant from, @RequestParam(required = false) Instant before) {
        return orders.list(user.getName(), page, size, state, from, before);
    }
    @DeleteMapping("/{id}") public OrderService.View cancel(Principal user,@PathVariable Long id){return orders.cancel(user.getName(),id);}
}
