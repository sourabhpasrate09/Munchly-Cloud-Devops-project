package com.munchly.delivery;

/**
 * What the frontend sees. status is CONFIRMED, PREPARING, OUT_FOR_DELIVERY or DELIVERED.
 * routeProgress (0..1) is how far the rider is along the road from restaurant to customer.
 */
public record DeliveryView(Long orderId, String restaurantName, String address,
                           String partnerName, String partnerVehicle, double partnerRating,
                           String status, int stageIndex, double routeProgress, int etaMinutes) {
}
