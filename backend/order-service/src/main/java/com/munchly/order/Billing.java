package com.munchly.order;

/** Pricing rules. The server always computes the bill; the browser only displays it. */
public final class Billing {

    public static final double FREE_DELIVERY_ABOVE = 400.0;
    public static final double DELIVERY_FEE = 40.0;
    public static final double TAX_RATE = 0.05;

    private Billing() {
    }

    public record Bill(double subtotal, double deliveryFee, double taxes, double total) {
    }

    public static Bill of(double subtotal) {
        double fee = subtotal >= FREE_DELIVERY_ABOVE ? 0.0 : DELIVERY_FEE;
        double taxes = round(subtotal * TAX_RATE);
        return new Bill(round(subtotal), fee, taxes, round(subtotal + fee + taxes));
    }

    static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
