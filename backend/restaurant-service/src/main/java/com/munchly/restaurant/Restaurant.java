package com.munchly.restaurant;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Menu is embedded in the restaurant document: one read gives the whole menu page. */
@Document(collection = "restaurants")
public record Restaurant(
        @Id String id,
        String name,
        List<String> cuisines,
        double rating,
        int deliveryMins,
        int costForTwo,
        String area,
        String offer,
        boolean pureVeg,
        String emoji,
        String accent,
        String imageUrl,
        List<MenuItem> menu) {
}
