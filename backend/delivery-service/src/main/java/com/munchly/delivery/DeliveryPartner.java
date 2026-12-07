package com.munchly.delivery;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "partners")
public record DeliveryPartner(@Id String id, String name, String vehicle, double rating) {
}
