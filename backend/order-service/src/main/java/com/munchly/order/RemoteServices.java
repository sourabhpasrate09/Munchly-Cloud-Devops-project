package com.munchly.order;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.ParameterizedTypeReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** HTTP calls from order-service to the other services. */
@Component
public class RemoteServices {

    private static final Logger log = LoggerFactory.getLogger(RemoteServices.class);

    public record MenuItemDto(String id, String name, double price) { }
    public record RestaurantDto(String id, String name, String emoji, String accent, List<MenuItemDto> menu) { }
    public record PaymentCall(Long orderId, Long userId, double amount, String method) { }
    public record PaymentResult(String status, String transactionRef, String failureReason) { }
    public record DeliveryStatus(String status) { }

    private final RestClient restaurants;
    private final RestClient payments;
    private final RestClient deliveries;

    public RemoteServices(RestClient.Builder builder,
                          @Value("${services.restaurant-url}") String restaurantUrl,
                          @Value("${services.payment-url}") String paymentUrl,
                          @Value("${services.delivery-url}") String deliveryUrl) {
        this.restaurants = builder.clone().baseUrl(restaurantUrl).build();
        this.payments = builder.clone().baseUrl(paymentUrl).build();
        this.deliveries = builder.clone().baseUrl(deliveryUrl).build();
    }

    public RestaurantDto getRestaurant(String id) {
        try {
            return restaurants.get().uri("/api/restaurants/{id}", id).retrieve().body(RestaurantDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Restaurant service is unavailable");
        }
    }

    public PaymentResult pay(PaymentCall call) {
        try {
            return payments.post().uri("/api/payments").body(call).retrieve().body(PaymentResult.class);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Payment service is unavailable");
        }
    }

    /** Best effort: the order stays confirmed even if no rider could be assigned right now. */
    public void createDelivery(Long orderId, String restaurantName, String address) {
        try {
            deliveries.post().uri("/api/deliveries")
                    .body(Map.of("orderId", orderId, "restaurantName", restaurantName, "address", address))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Could not create delivery for order {}: {}", orderId, e.getMessage());
        }
    }

    /** Full tracking view, passed straight through to the frontend. */
    public Map<String, Object> tracking(Long orderId) {
        try {
            return deliveries.get().uri("/api/deliveries/order/{id}", orderId)
                    .retrieve().body(new ParameterizedTypeReference<Map<String, Object>>() { });
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Tracking is not available for this order yet");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Delivery service is unavailable");
        }
    }

    public Optional<String> deliveryStatus(Long orderId) {
        try {
            DeliveryStatus s = deliveries.get().uri("/api/deliveries/order/{id}", orderId)
                    .retrieve().body(DeliveryStatus.class);
            return Optional.ofNullable(s).map(DeliveryStatus::status);
        } catch (RestClientException e) {
            return Optional.empty();
        }
    }
}
