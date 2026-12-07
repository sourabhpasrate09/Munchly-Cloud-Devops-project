package com.munchly.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record OrderRequest(@NotBlank String restaurantId,
                           @Valid @NotEmpty List<Item> items,
                           @NotBlank String deliveryAddress,
                           @NotBlank String paymentMethod) {

    public record Item(@NotBlank String itemId, @Min(1) @Max(20) int quantity) {
    }
}
