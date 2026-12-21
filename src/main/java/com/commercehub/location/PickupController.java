package com.commercehub.location;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api")
class PickupController{
    record Input(@NotBlank @Size(max=120)String name,double latitude,double longitude){}
    private final PickupService service;
    PickupController(PickupService service){this.service=service;}
    @PostMapping("/admin/pickup-points") @ResponseStatus(HttpStatus.CREATED)
    PickupService.View add(@Valid @RequestBody Input input){return service.add(input.name(),input.latitude(),input.longitude());}
    @GetMapping("/pickup-points/nearby")
    List<PickupService.View> nearby(@RequestParam double latitude,@RequestParam double longitude,@RequestParam(defaultValue="5")double radiusKm){
        return service.nearby(latitude,longitude,radiusKm);
    }
}
