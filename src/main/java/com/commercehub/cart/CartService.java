package com.commercehub.cart;

import com.commercehub.auth.AccountRepository;
import com.commercehub.catalog.ProductRepository;
import com.commercehub.common.ApiException;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CartService{
    record Item(Long productId,String name,int quantity,BigDecimal price,boolean available){}
    private final CartRepository carts;private final ProductRepository products;private final AccountRepository accounts;
    CartService(CartRepository carts,ProductRepository products,AccountRepository accounts){this.carts=carts;this.products=products;this.accounts=accounts;}
    @Transactional(readOnly=true)
    public List<Item> list(String email){return carts.findByAccountEmailOrderByIdAsc(email).stream().map(this::view).toList();}
    @Transactional
    public Item set(String email,Long productId,int quantity){
        if(quantity<1||quantity>1000)throw ApiException.invalid("Quantity must be 1–1000");
        var account=accounts.lockByEmail(email).orElseThrow(()->ApiException.missing("Account"));
        var product=products.findByIdAndActiveTrue(productId).orElseThrow(()->ApiException.missing("Product"));
        var line=carts.findByAccountEmailAndProductId(email,productId).orElseGet(()->new CartLine(account,product,quantity));
        line.setQuantity(quantity);return view(carts.save(line));
    }
    @Transactional
    public void remove(String email,Long productId){
        accounts.lockByEmail(email).orElseThrow(()->ApiException.missing("Account"));
        carts.findByAccountEmailAndProductId(email,productId).ifPresent(carts::delete);
    }
    private Item view(CartLine line){var p=line.getProduct();return new Item(p.getId(),p.getName(),line.getQuantity(),p.getPrice(),p.isActive());}
}
