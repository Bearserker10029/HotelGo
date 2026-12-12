package com.example.hotelgo.client.viewmodel;

import static org.junit.Assert.assertEquals;

import android.app.Application;

import com.example.hotelgo.ai.HotelAssistant;
import com.example.hotelgo.ai.SearchIntent;
import com.example.hotelgo.client.SearchCriteria;
import com.example.hotelgo.model.AiMessage;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/** Envío, fallo y reintento con una IA simulada. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
public class AiChatViewModelTest {

    private final List<String> saved = new ArrayList<>();
    private final List<HotelAssistant.Callback> calls = new ArrayList<>();
    private AiChatViewModel viewModel;

    @Before
    public void setUp() {
        SearchCriteria.apply("Lima", 2, 0, 0, SearchCriteria.SORT_NONE);
        viewModel = new AiChatViewModel();
        viewModel.setDependencies((message, context, callback) -> calls.add(callback),
                (uid, sender, text, ids) -> saved.add(uid + ":" + sender));
    }

    private static void idle() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
    }

    private void send() {
        viewModel.send("u1", "hotel en Surco", new ArrayList<>());
    }

    @Test
    public void fallo_noCambiaFiltros_yReintentarNoDuplicaElMensaje() throws Exception {
        send();
        calls.get(0).onError(new RuntimeException("sin red"));
        idle();
        assertEquals(2, calls.size()); // reintento automático
        assertEquals(AiChatViewModel.State.THINKING, viewModel.getState().getValue());
        calls.get(1).onError(new RuntimeException("sin red"));
        idle();
        assertEquals(AiChatViewModel.State.ERROR, viewModel.getState().getValue());
        assertEquals("Lima", SearchCriteria.getLocation());
        assertEquals(1, saved.size());

        viewModel.retry();
        calls.get(2).onIntent(SearchIntent.parse("{\"intent\":\"search\",\"location\":\"Surco\"}"));
        idle();
        assertEquals(AiChatViewModel.State.IDLE, viewModel.getState().getValue());
        assertEquals("Surco", SearchCriteria.getLocation());
        assertEquals(2, saved.size());
        assertEquals("u1:" + AiMessage.FROM_AI, saved.get(1));
    }

    @Test
    public void unFalloPuntual_seReintentaSoloYResponde() throws Exception {
        send();
        calls.get(0).onError(new RuntimeException("403"));
        idle();
        calls.get(1).onIntent(SearchIntent.parse("{\"intent\":\"search\",\"location\":\"Surco\"}"));
        idle();
        assertEquals(AiChatViewModel.State.IDLE, viewModel.getState().getValue());
        assertEquals("Surco", SearchCriteria.getLocation());
    }

    @Test
    public void noAceptaOtroMensajeMientrasPiensa() {
        send();
        assertEquals(false, viewModel.send("u1", "otro", new ArrayList<>()));
        assertEquals(1, calls.size());
    }

    @Test
    public void sinRespuesta_venceElTiempo_eIgnoraLaRespuestaTardia() throws Exception {
        send();
        Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofSeconds(61)); // vence el primer intento y se reintenta
        assertEquals(AiChatViewModel.State.THINKING, viewModel.getState().getValue());
        Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofSeconds(31));
        assertEquals(AiChatViewModel.State.ERROR, viewModel.getState().getValue());
        calls.get(0).onIntent(SearchIntent.parse("{\"intent\":\"search\",\"location\":\"Surco\"}"));
        idle();
        assertEquals("Lima", SearchCriteria.getLocation());
        assertEquals(1, saved.size());
    }

    @Test
    public void cambioDeCuenta_descartaLaRespuestaPendiente() throws Exception {
        send();
        viewModel.bindUser("u2");
        calls.get(0).onIntent(SearchIntent.parse("{\"intent\":\"search\",\"location\":\"Surco\"}"));
        idle();
        assertEquals(1, saved.size());
        assertEquals("Lima", SearchCriteria.getLocation());
    }
}
