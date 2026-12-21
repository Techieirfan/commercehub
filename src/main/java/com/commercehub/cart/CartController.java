package com.commercehub.cart;

import java.security.Principal;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/cart")
class CartController{
    record Quantity(@Min(1) @Max(1000) int quantity){}
    private final CartService service;
    CartController(CartService service){this.service=service;}
    @GetMapping List<CartService.Item> get(Principal user){return service.list(user.getName());}
    @PutMapping("/{productId}") CartService.Item put(Principal user,@PathVariable Long productId,@Valid @RequestBody Quantity input){return service.set(user.getName(),productId,input.quantity());}
    @DeleteMapping("/{productId}") @ResponseStatus(HttpStatus.NO_CONTENT) void remove(Principal user,@PathVariable Long productId){service.remove(user.getName(),productId);}
}
