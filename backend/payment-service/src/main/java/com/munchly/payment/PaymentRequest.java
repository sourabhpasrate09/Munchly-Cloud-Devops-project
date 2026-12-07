package com.munchly.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PaymentRequest(@NotNull Long orderId, @NotNull Long userId,
                             @Positive double amount, @NotBlank String method) {
}
