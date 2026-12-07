package com.munchly.restaurant;

public record MenuItem(String id, String name, String description, double price,
                       boolean veg, String category, boolean bestseller, String emoji, String imageUrl) {
}
