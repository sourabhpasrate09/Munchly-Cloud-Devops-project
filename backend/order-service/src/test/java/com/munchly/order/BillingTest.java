package com.munchly.order;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BillingTest {

    @Test
    void smallOrdersPayDeliveryFee() {
        Billing.Bill bill = Billing.of(300);
        assertEquals(40.0, bill.deliveryFee(), 0.001);
        assertEquals(15.0, bill.taxes(), 0.001);
        assertEquals(355.0, bill.total(), 0.001);
    }

    @Test
    void ordersAtOrAboveThresholdDeliverFree() {
        Billing.Bill bill = Billing.of(500);
        assertEquals(0.0, bill.deliveryFee(), 0.001);
        assertEquals(25.0, bill.taxes(), 0.001);
        assertEquals(525.0, bill.total(), 0.001);
    }
}
