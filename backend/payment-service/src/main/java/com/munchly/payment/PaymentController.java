package com.munchly.payment;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Internal API: called by order-service, not exposed through the gateway. */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private static final Set<String> METHODS = Set.of("UPI", "CARD", "COD");

    private final PaymentRepository repository;
    private final double maxAmount;

    public PaymentController(PaymentRepository repository, @Value("${payment.max-amount}") double maxAmount) {
        this.repository = repository;
        this.maxAmount = maxAmount;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payment pay(@Valid @RequestBody PaymentRequest req) {
        String method = req.method().toUpperCase();
        if (!METHODS.contains(method)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported payment method: " + req.method());
        }
        Payment p = new Payment();
        p.setOrderId(req.orderId());
        p.setUserId(req.userId());
        p.setAmount(req.amount());
        p.setMethod(method);
        p.setTransactionRef("TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase());

        if (req.amount() > maxAmount) {
            p.setStatus("FAILED");
            p.setFailureReason("Amount is above the per-transaction limit of ₹" + (long) maxAmount);
        } else {
            p.setStatus("COD".equals(method) ? "PENDING_COLLECTION" : "SUCCESS");
        }
        return repository.save(p);
    }

    @GetMapping("/order/{orderId}")
    public List<Payment> forOrder(@PathVariable Long orderId) {
        return repository.findByOrderIdOrderByIdDesc(orderId);
    }
}
