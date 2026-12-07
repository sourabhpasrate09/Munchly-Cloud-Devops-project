package com.munchly.delivery;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "deliveries")
public record Delivery(@Id String id, Long orderId, String restaurantName, String address,
                       String partnerName, String partnerVehicle, double partnerRating,
                       Instant createdAt, int baseEtaMinutes) {
}
