package com.munchly.restaurant;

import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private final RestaurantRepository repository;

    public RestaurantController(RestaurantRepository repository) {
        this.repository = repository;
    }

    /** Search by restaurant, cuisine or dish name. Filtering is done in memory: fine for a small catalog. */
    @GetMapping
    public List<RestaurantSummary> list(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) String cuisine,
                                        @RequestParam(defaultValue = "false") boolean veg,
                                        @RequestParam(defaultValue = "0") double minRating,
                                        @RequestParam(defaultValue = "rating") String sort) {
        String needle = q == null ? "" : q.trim().toLowerCase();
        Comparator<Restaurant> order = switch (sort) {
            case "time" -> Comparator.comparingInt(Restaurant::deliveryMins);
            case "cost" -> Comparator.comparingInt(Restaurant::costForTwo);
            default -> Comparator.comparingDouble(Restaurant::rating).reversed();
        };
        return repository.findAll().stream()
                .filter(r -> !veg || r.pureVeg())
                .filter(r -> r.rating() >= minRating)
                .filter(r -> cuisine == null || cuisine.isBlank() || r.cuisines().contains(cuisine))
                .filter(r -> needle.isEmpty() || matches(r, needle))
                .sorted(order)
                .map(RestaurantSummary::from)
                .toList();
    }

    @GetMapping("/cuisines")
    public List<String> cuisines() {
        return repository.findAll().stream()
                .flatMap(r -> r.cuisines().stream())
                .distinct().sorted().toList();
    }

    @GetMapping("/{id}")
    public Restaurant one(@PathVariable String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
    }

    private static boolean matches(Restaurant r, String needle) {
        return r.name().toLowerCase().contains(needle)
                || r.cuisines().stream().anyMatch(c -> c.toLowerCase().contains(needle))
                || r.menu().stream().anyMatch(m -> m.name().toLowerCase().contains(needle));
    }
}
