package com.commercehub.profile;

import com.commercehub.auth.AccountRepository;
import com.commercehub.common.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/addresses")
class AddressController{
    record Input(@NotBlank @Size(max=200)String street,@NotBlank @Size(max=80)String city,@NotBlank @Size(max=80)String state,@NotBlank @Size(max=12)String postalCode){}
    record View(Long id,String street,String city,String state,String postalCode){}
    private final AddressRepository addresses;private final AccountRepository accounts;
    AddressController(AddressRepository addresses,AccountRepository accounts){this.addresses=addresses;this.accounts=accounts;}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @Transactional
    View create(Principal principal,@Valid @RequestBody Input input){
        var account=accounts.findByEmail(principal.getName()).orElseThrow(()->ApiException.missing("Account"));
        return view(addresses.save(new Address(account,input.street(),input.city(),input.state(),input.postalCode())));
    }
    @GetMapping @Transactional(readOnly=true)
    List<View> list(Principal principal){return addresses.findByAccountEmailOrderByIdAsc(principal.getName()).stream().map(this::view).toList();}
    @GetMapping("/cities")
    List<String> cities(Principal principal){return addresses.cities(principal.getName());}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Transactional
    void delete(Principal principal,@PathVariable Long id){addresses.delete(addresses.findByIdAndAccountEmail(id,principal.getName()).orElseThrow(()->ApiException.missing("Address")));}
    private View view(Address a){return new View(a.getId(),a.getStreet(),a.getCity(),a.getState(),a.getPostalCode());}
}
