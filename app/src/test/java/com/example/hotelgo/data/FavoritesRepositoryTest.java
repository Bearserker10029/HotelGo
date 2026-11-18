package com.example.hotelgo.data;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/**
 * Robolectric simula un Context real de Android en la JVM: se prueba SharedPreferences sin emulador.
 * Cliente: hoteles favoritos.
 */
@RunWith(RobolectricTestRunner.class)
public class FavoritesRepositoryTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        // Cada prueba arranca sin favoritos
        context.getSharedPreferences("cliente_favoritos", Context.MODE_PRIVATE).edit().clear().commit();
    }

    @Test
    public void unHotelNuevoNoEsFavorito() {
        assertFalse(FavoritesRepository.isFavorite(context, 3));
    }

    @Test
    public void toggle_agregaYLuegoQuitaElHotel() {
        assertTrue("Queda en favoritos", FavoritesRepository.toggle(context, 3));
        assertTrue(FavoritesRepository.isFavorite(context, 3));

        assertFalse("Ya no está en favoritos", FavoritesRepository.toggle(context, 3));
        assertFalse(FavoritesRepository.isFavorite(context, 3));
    }

    @Test
    public void toggle_noAfectaALosOtrosHoteles() {
        FavoritesRepository.toggle(context, 1);
        FavoritesRepository.toggle(context, 2);
        FavoritesRepository.toggle(context, 1); // quita el 1

        assertFalse(FavoritesRepository.isFavorite(context, 1));
        assertTrue(FavoritesRepository.isFavorite(context, 2));
    }
}
