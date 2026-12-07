package com.munchly.order;

import jakarta.persistence.Embeddable;

@Embeddable
public record OrderLine(String itemId, String name, double price, int quantity) {
}
