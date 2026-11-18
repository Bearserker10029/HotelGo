package com.example.hotelgo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.model.PaymentMethod;

import org.junit.Test;

/** La tarjeta (simulada) debe tener 16 dígitos y solo se guardan la marca y los últimos 4. */
public class PaymentRepositoryTest {

    @Test
    public void add_conMenosOMasDe16Digitos_noGuardaNada() {
        int antes = PaymentRepository.getMethods().size();

        assertNull(PaymentRepository.add("411111111111111"));     // 15
        assertNull(PaymentRepository.add("41111111111111111"));   // 17
        assertNull(PaymentRepository.add("4111 1111"));
        assertNull(PaymentRepository.add(""));
        assertNull(PaymentRepository.add(null));

        assertEquals(antes, PaymentRepository.getMethods().size());
    }

    @Test
    public void add_con16Digitos_guardaMarcaYUltimosCuatro() {
        PaymentMethod visa = PaymentRepository.add("4111 1111 1111 1234");

        assertNotNull(visa);
        assertEquals("Visa", visa.getName());
        assertEquals("•••• 1234", visa.getLastDigits());
        assertTrue(PaymentRepository.getMethods().contains(visa));
    }

    @Test
    public void add_reconoceMastercardYOtrasMarcas() {
        assertEquals("Mastercard", PaymentRepository.add("5555555555554444").getName());
        assertEquals("Tarjeta", PaymentRepository.add("9999999999995678").getName());
    }

    @Test
    public void add_cadaTarjetaRecibeUnIdDistinto() {
        PaymentMethod a = PaymentRepository.add("4111111111110001");
        PaymentMethod b = PaymentRepository.add("4111111111110002");
        assertTrue(b.getId() > a.getId());
    }

    @Test
    public void remove_quitaLaTarjeta() {
        PaymentMethod card = PaymentRepository.add("4111111111119999");
        PaymentRepository.remove(card);
        assertTrue(!PaymentRepository.getMethods().contains(card));
    }
}
