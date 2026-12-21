package com.commercehub.payment;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/orders/{id}")
public class PaymentController{
    private final PaymentService payments;
    PaymentController(PaymentService payments){this.payments=payments;}
    @PostMapping("/pay") public PaymentService.Receipt pay(Principal user,@PathVariable Long id){return payments.pay(user.getName(),id);}
    @PostMapping("/refund") public PaymentService.Receipt refund(Principal user,@PathVariable Long id){return payments.refund(user.getName(),id);}
}
