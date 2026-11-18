package com.example.hotelgo.payment;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.text.Editable;
import android.widget.EditText;

import androidx.test.core.app.ApplicationProvider;

import com.example.hotelgo.util.CardExpiryFormatter;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** Robolectric: se escribe y se borra en un EditText de verdad, como lo haría el teclado. */
@RunWith(RobolectricTestRunner.class)
public class CardTextWatchersTest {

    private EditText number;
    private EditText expiry;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        number = new EditText(context);
        CardTextWatchers.formatNumber(number);
        expiry = new EditText(context);
        CardExpiryFormatter.attach(expiry);
    }

    private static void type(EditText field, String digits) {
        for (char c : digits.toCharArray()) field.getText().append(c);
    }

    private static void backspace(EditText field) {
        Editable text = field.getText();
        if (text.length() > 0) text.delete(text.length() - 1, text.length());
    }

    @Test
    public void vencimiento_laBarraAparecaSolaAlEscribirElMes() {
        type(expiry, "1");
        assertEquals("1", expiry.getText().toString());
        type(expiry, "2");
        assertEquals("12/", expiry.getText().toString());
        type(expiry, "2");
        type(expiry, "8");
        assertEquals("12/28", expiry.getText().toString());
    }

    @Test
    public void vencimiento_unMesDeUnaCifraSeCompletaConCero() {
        type(expiry, "3");
        assertEquals("03/", expiry.getText().toString());
        type(expiry, "27");
        assertEquals("03/27", expiry.getText().toString());
    }

    @Test
    public void vencimiento_sePuedeBorrarLaBarraSinQueVuelvaAAparecer() {
        type(expiry, "122");
        assertEquals("12/2", expiry.getText().toString());
        backspace(expiry);                                   // quita el "2": la "/" ya no tiene año y se va sola
        assertEquals("12", expiry.getText().toString());
        backspace(expiry);                                   // no se vuelve a escribir la "/"
        assertEquals("1", expiry.getText().toString());
    }

    @Test
    public void vencimiento_noAceptaMasDeMmAa() {
        type(expiry, "122899");
        assertEquals("12/28", expiry.getText().toString());
    }

    @Test
    public void numero_seAgrupaDeCuatroEnCuatro() {
        type(number, "4111111111111111");
        assertEquals("4111 1111 1111 1111", number.getText().toString());
    }

    @Test
    public void numero_sePuedeBorrarSinQuedarEspaciosSueltos() {
        type(number, "41111");
        assertEquals("4111 1", number.getText().toString());
        backspace(number);
        assertEquals("4111", number.getText().toString());
    }

    @Test
    public void numero_noPasaDe16Digitos() {
        type(number, "41111111111111119999");
        assertEquals("4111 1111 1111 1111", number.getText().toString());
    }
}
