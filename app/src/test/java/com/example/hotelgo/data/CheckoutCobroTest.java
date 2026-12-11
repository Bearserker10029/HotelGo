package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.model.PendingCheckout;

import org.junit.Test;

import java.util.List;

/** Con dos checkouts pendientes, cobrar uno no debe cobrar el otro. */
public class CheckoutCobroTest {

    @Test
    public void cobrarUnoDejaElOtroPendiente() {
        CheckoutChargeRepository.reset();
        PendingCheckout a = CheckoutChargeRepository.addFromApp("Ana", "101", "HG-AAA", 100, "Visa 1111", 5, "ok");
        PendingCheckout b = CheckoutChargeRepository.addFromApp("Beto", "102", "HG-BBB", 200, "Visa 2222", 4, "ok");

        CheckoutChargeRepository.markCharged(a.getId());

        List<PendingCheckout> pendientes = CheckoutChargeRepository.getAppAlerts();
        assertEquals(1, pendientes.size());
        assertEquals(b.getId(), pendientes.get(0).getId());
        assertTrue(a.isCharged());
        CheckoutChargeRepository.reset();
    }
}
