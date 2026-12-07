package com.munchly.restaurant;

import java.util.List;

/** Lightweight version used by the listing page (no menu). */
public record RestaurantSummary(String id, String name, List<String> cuisines, double rating, int deliveryMins,
                                int costForTwo, String area, String offer, boolean pureVeg,
                                String emoji, String accent, String imageUrl) {

    static RestaurantSummary from(Restaurant r) {
        return new RestaurantSummary(r.id(), r.name(), r.cuisines(), r.rating(), r.deliveryMins(),
                r.costForTwo(), r.area(), r.offer(), r.pureVeg(), r.emoji(), r.accent(), r.imageUrl());
    }
}
