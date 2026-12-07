package com.munchly.delivery;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DeliveryService {

    private static final String[] STATUSES = {"CONFIRMED", "PREPARING", "OUT_FOR_DELIVERY", "DELIVERED"};

    private final DeliveryRepository deliveries;
    private final PartnerRepository partners;
    private final long stepSeconds;

    public DeliveryService(DeliveryRepository deliveries, PartnerRepository partners,
                           @Value("${delivery.step-seconds}") long stepSeconds) {
        this.deliveries = deliveries;
        this.partners = partners;
        this.stepSeconds = Math.max(1, stepSeconds);
    }

    /** Assigns a rider to an order. Safe to call twice for the same order. */
    public DeliveryView assign(Long orderId, String restaurantName, String address) {
        Delivery existing = deliveries.findByOrderId(orderId).orElse(null);
        if (existing != null) {
            return toView(existing);
        }
        List<DeliveryPartner> all = partners.findAll();
        if (all.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No delivery partners available");
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        DeliveryPartner p = all.get(random.nextInt(all.size()));
        Delivery saved = deliveries.save(new Delivery(null, orderId, restaurantName, address,
                p.name(), p.vehicle(), p.rating(), Instant.now(), random.nextInt(22, 41)));
        return toView(saved);
    }

    public DeliveryView forOrder(Long orderId) {
        return deliveries.findByOrderId(orderId).map(this::toView)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No delivery for this order"));
    }

    private DeliveryView toView(Delivery d) {
        long elapsed = Math.max(0, Duration.between(d.createdAt(), Instant.now()).toSeconds());
        int stage = (int) Math.min(3, elapsed / stepSeconds);
        double overall = Math.min(1.0, (double) elapsed / (stepSeconds * 3));
        double route = stage < 2 ? 0.0 : Math.min(1.0, (double) (elapsed - 2 * stepSeconds) / stepSeconds);
        int eta = stage == 3 ? 0 : (int) Math.ceil(d.baseEtaMinutes() * (1 - overall));
        return new DeliveryView(d.orderId(), d.restaurantName(), d.address(), d.partnerName(),
                d.partnerVehicle(), d.partnerRating(), STATUSES[stage], stage, route, eta);
    }
}
