package com.munchly.order;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** The gateway validates the JWT and passes the caller's id in the X-User-Id header. */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order place(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody OrderRequest request) {
        return service.place(userId, request);
    }

    @GetMapping
    public List<Order> mine(@RequestHeader("X-User-Id") Long userId) {
        return service.list(userId);
    }

    @GetMapping("/{id}")
    public Order one(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return service.get(userId, id);
    }

    @GetMapping("/{id}/tracking")
    public Map<String, Object> tracking(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return service.tracking(userId, id);
    }
}
