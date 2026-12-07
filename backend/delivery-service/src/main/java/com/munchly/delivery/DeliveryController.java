package com.munchly.delivery;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    public record CreateDelivery(@NotNull Long orderId, @NotBlank String restaurantName, @NotBlank String address) {
    }

    private final DeliveryService service;

    public DeliveryController(DeliveryService service) {
        this.service = service;
    }

    /** Internal: called by order-service once payment succeeds. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryView create(@Valid @RequestBody CreateDelivery req) {
        return service.assign(req.orderId(), req.restaurantName(), req.address());
    }

    /** Public (through the gateway): live tracking for the order page. */
    @GetMapping("/order/{orderId}")
    public DeliveryView track(@PathVariable Long orderId) {
        return service.forOrder(orderId);
    }
}
