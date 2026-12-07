package com.munchly.order;

import com.munchly.order.RemoteServices.MenuItemDto;
import com.munchly.order.RemoteServices.PaymentCall;
import com.munchly.order.RemoteServices.PaymentResult;
import com.munchly.order.RemoteServices.RestaurantDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    private static final Set<String> LIVE = Set.of("CONFIRMED", "PREPARING", "OUT_FOR_DELIVERY");
    private static final Set<String> PAID = Set.of("SUCCESS", "PENDING_COLLECTION");

    private final OrderRepository repository;
    private final RemoteServices remote;

    public OrderService(OrderRepository repository, RemoteServices remote) {
        this.repository = repository;
        this.remote = remote;
    }

    /**
     * Place order flow: price the cart from the restaurant's own menu, save the order,
     * take payment, then ask delivery-service to assign a rider.
     */
    public Order place(Long userId, OrderRequest req) {
        RestaurantDto restaurant = remote.getRestaurant(req.restaurantId());
        Map<String, MenuItemDto> menu = restaurant.menu().stream()
                .collect(Collectors.toMap(MenuItemDto::id, Function.identity()));

        List<OrderLine> lines = new ArrayList<>();
        double subtotal = 0;
        for (OrderRequest.Item item : req.items()) {
            MenuItemDto dish = menu.get(item.itemId());
            if (dish == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Item not on this menu: " + item.itemId());
            }
            lines.add(new OrderLine(dish.id(), dish.name(), dish.price(), item.quantity()));
            subtotal += dish.price() * item.quantity();
        }
        Billing.Bill bill = Billing.of(subtotal);

        Order order = new Order();
        order.setUserId(userId);
        order.setRestaurantId(restaurant.id());
        order.setRestaurantName(restaurant.name());
        order.setRestaurantEmoji(restaurant.emoji());
        order.setRestaurantAccent(restaurant.accent());
        order.setItems(lines);
        order.setSubtotal(bill.subtotal());
        order.setDeliveryFee(bill.deliveryFee());
        order.setTaxes(bill.taxes());
        order.setTotal(bill.total());
        order.setDeliveryAddress(req.deliveryAddress());
        order.setPaymentMethod(req.paymentMethod().toUpperCase());
        order.setStatus("PENDING");
        order = repository.save(order);

        PaymentResult payment = remote.pay(new PaymentCall(order.getId(), userId, bill.total(), order.getPaymentMethod()));
        order.setPaymentStatus(payment.status());
        order.setPaymentRef(payment.transactionRef());
        if (!PAID.contains(payment.status())) {
            order.setStatus("PAYMENT_FAILED");
            repository.save(order);
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    payment.failureReason() != null ? payment.failureReason() : "Payment failed");
        }
        order.setStatus("CONFIRMED");
        order = repository.save(order);

        remote.createDelivery(order.getId(), order.getRestaurantName(), order.getDeliveryAddress());
        return order;
    }

    public List<Order> list(Long userId) {
        List<Order> orders = repository.findByUserIdOrderByIdDesc(userId);
        orders.forEach(this::syncStatus);
        return orders;
    }

    public Order get(Long userId, Long id) {
        Order order = repository.findById(id)
                .filter(o -> o.getUserId().equals(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        syncStatus(order);
        return order;
    }

    public Map<String, Object> tracking(Long userId, Long id) {
        get(userId, id); // 404 unless the order belongs to this user
        return remote.tracking(id);
    }

    /** Pull the latest stage from delivery-service while an order is still in progress. */
    private void syncStatus(Order order) {
        if (!LIVE.contains(order.getStatus())) {
            return;
        }
        remote.deliveryStatus(order.getId()).ifPresent(latest -> {
            if (!latest.equals(order.getStatus())) {
                order.setStatus(latest);
                repository.save(order);
            }
        });
    }
}
