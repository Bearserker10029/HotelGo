package com.example.hotelgo.client.fragments;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.AiChatAdapter;
import com.example.hotelgo.client.SearchCriteria;
import com.example.hotelgo.firestore.ChatIaFirestore;
import com.example.hotelgo.model.AiMessage;
import com.example.hotelgo.model.ChatMessage;
import com.example.hotelgo.model.Hotel;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tarjetas del chat IA, historial guardado y controles de búsqueda. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
public class AiChatUiTest {

    private static AppCompatActivity activity() {
        ActivityController<AppCompatActivity> controller = Robolectric.buildActivity(AppCompatActivity.class);
        controller.get().setTheme(R.style.Theme_HotelGo_Client);
        return controller.setup().get();
    }

    private static void layout(View view) {
        view.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(3000, View.MeasureSpec.EXACTLY));
        view.layout(0, 0, 1000, 3000);
    }

    @Test
    public void tocarUnaRecomendacion_abreElHotelCorrecto() {
        Hotel hotel = new Hotel(42, "Hotel Surco", "Lima", 4.5f, 1, "Surco", "", 0, 0);
        List<Integer> opened = new ArrayList<>();
        AiChatAdapter adapter = new AiChatAdapter(id -> id == 42 ? hotel : null, new AiChatAdapter.Actions() {
            @Override public void onHotel(Hotel h) { opened.add(h.getId()); }
            @Override public void onSeeAll() {}
        });
        RecyclerView list = new RecyclerView(activity());
        list.setLayoutManager(new LinearLayoutManager(list.getContext()));
        list.setAdapter(adapter);
        // El 7 ya no existe: se omite
        adapter.setMessages(Arrays.asList(new AiMessage("1", AiMessage.FROM_AI, "ok", 0, Arrays.asList(7, 42))));
        layout(list);
        RecyclerView cards = list.getChildAt(0).findViewById(R.id.rvAiHotels);
        assertEquals(1, cards.getAdapter().getItemCount());
        cards.getChildAt(0).performClick();
        assertEquals(Arrays.asList(42), opened);
        assertEquals(42, AiChatFragment.detailArgs(42).getInt(HotelDetailFragment.ARG_HOTEL_ID));
    }

    @Test
    public void historialDeFirestore_seRestaura_yToleraDatosRaros() {
        Map<String, Object> data = new HashMap<>();
        data.put("emisor", AiMessage.FROM_AI);
        data.put("texto", "Encontré 1 hotel.");
        data.put("fecha", 123L);
        data.put("hotelIds", Arrays.asList(42L, "basura"));
        AiMessage message = ChatIaFirestore.fromData("a", data);
        assertEquals(Arrays.asList(42), message.getHotelIds());
        assertEquals(123L, message.getTimestamp());

        data.put("hotelIds", "no es lista");
        data.put("fecha", "ayer");
        assertEquals(0, ChatIaFirestore.fromData("b", data).getHotelIds().size());
        assertEquals("", ChatIaFirestore.fromData("c", null).getText());
    }

    @Test
    public void losControlesSeActualizanCuandoLaIaCambiaLosCriterios() {
        SearchCriteria.apply("", 2, 0, 0, SearchCriteria.SORT_NONE);
        AppCompatActivity activity = activity();
        FrameLayout container = new FrameLayout(activity);
        container.setId(View.generateViewId());
        activity.setContentView(container);
        SearchPreferencesFragment fragment = new SearchPreferencesFragment();
        activity.getSupportFragmentManager().beginTransaction().add(container.getId(), fragment).commitNow();

        SearchCriteria.apply("Surco", 4, 1, 1, SearchCriteria.SORT_BEST_RATED);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        View view = fragment.requireView();
        assertEquals(3, ((SeekBar) view.findViewById(R.id.seekAdults)).getProgress());
        assertEquals(1, ((SeekBar) view.findViewById(R.id.seekChildren)).getProgress());
        assertEquals(1, ((SeekBar) view.findViewById(R.id.seekPets)).getProgress());
        assertEquals("Adultos: 4", ((TextView) view.findViewById(R.id.tvAdults)).getText().toString());
        assertEquals(4, SearchCriteria.getAdults());
        assertEquals(1, SearchCriteria.getPets());
    }

    @Test
    public void chatDeReserva_conservaQuienEnviaYQuienRecibe() {
        ChatMessage bot = new ChatMessage(ChatMessage.FROM_BOT, "hola", 0);
        assertEquals(ChatMessage.TYPE_RECEIVED, bot.getTypeFor(ChatMessage.FROM_CLIENT));
        assertEquals(ChatMessage.TYPE_SENT, bot.getTypeFor(ChatMessage.FROM_HOTEL));
        ChatMessage client = new ChatMessage(ChatMessage.FROM_CLIENT, "hola", 0);
        assertEquals(ChatMessage.TYPE_SENT, client.getTypeFor(ChatMessage.FROM_CLIENT));
        assertEquals(ChatMessage.TYPE_RECEIVED, client.getTypeFor(ChatMessage.FROM_HOTEL));
    }
}
