package com.example.hotelgo.client.viewmodel;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.hotelgo.ai.AiReply;
import com.example.hotelgo.ai.GeminiHotelAssistant;
import com.example.hotelgo.ai.HotelAssistant;
import com.example.hotelgo.ai.SearchIntent;
import com.example.hotelgo.client.HotelSearch;
import com.example.hotelgo.client.SearchCriteria;
import com.example.hotelgo.data.AvailabilityRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.firestore.ChatIaFirestore;
import com.example.hotelgo.model.AiMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Envía los mensajes a Gemini. Vive en la Activity: rotar o salir del chat no duplica ni pierde la respuesta.
 * Si Gemini falla queda en ERROR sin tocar los filtros; reintentar no vuelve a guardar el mensaje del cliente.
 */
public class AiChatViewModel extends ViewModel {

    public enum State { IDLE, THINKING, ERROR }

    /** Dónde se guarda la conversación (Firestore; en las pruebas, memoria). */
    public interface Store {
        void save(String uid, String sender, String text, List<Integer> hotelIds);
    }

    private static final String TAG = "AiChatViewModel";
    /** Primer intento: Gemini (con App Check por medio) a veces tarda más de 30 s en responder. */
    private static final long TIMEOUT_MS = 60_000;
    /** Si el primer intento falla se reintenta una vez, con menos espera. */
    private static final long RETRY_TIMEOUT_MS = 30_000;

    private final MutableLiveData<State> state = new MutableLiveData<>(State.IDLE);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private HotelAssistant assistant;
    private int attempt;
    private Store store = ChatIaFirestore::enviar;
    private String pendingUid;
    private String pendingText;
    private String pendingContext;
    /** Identifica la petición vigente: una respuesta tardía o vencida se ignora. */
    private int requestId;

    public AiChatViewModel() {}

    @androidx.annotation.VisibleForTesting
    public void setDependencies(HotelAssistant assistant, Store store) {
        this.assistant = assistant;
        this.store = store;
    }

    public LiveData<State> getState() { return state; }

    /** false si ya hay una respuesta en camino. */
    public boolean send(@NonNull String uid, @NonNull String text, @NonNull List<AiMessage> history) {
        if (state.getValue() == State.THINKING) return false;
        pendingUid = uid;
        pendingText = text;
        pendingContext = buildContext(history);
        store.save(uid, AiMessage.FROM_CLIENT, text, new ArrayList<>());
        ask();
        return true;
    }

    public void retry() {
        if (state.getValue() != State.ERROR || pendingText == null) return;
        ask();
    }

    /** Al cambiar de cuenta se descarta lo pendiente de la anterior. */
    public void bindUser(@NonNull String uid) {
        if (pendingUid != null && !pendingUid.equals(uid)) {
            requestId++;
            handler.removeCallbacksAndMessages(null);
            pendingUid = null;
            pendingText = null;
            state.setValue(State.IDLE);
        }
    }

    private void ask() {
        attempt = 0;
        send(TIMEOUT_MS);
    }

    private void send(long timeoutMs) {
        int id = ++requestId;
        state.setValue(State.THINKING);
        handler.postDelayed(() -> fail(id, new java.util.concurrent.TimeoutException()), timeoutMs);
        try {
            if (assistant == null) assistant = new GeminiHotelAssistant();
            assistant.interpret(pendingText, pendingContext, new HotelAssistant.Callback() {
                @Override public void onIntent(@NonNull SearchIntent intent) {
                    handler.post(() -> succeed(id, intent));
                }
                @Override public void onError(@NonNull Throwable error) {
                    handler.post(() -> fail(id, error));
                }
            });
        } catch (Exception e) {
            fail(id, e);
        }
    }

    private void succeed(int id, SearchIntent intent) {
        if (id != requestId) return;
        handler.removeCallbacksAndMessages(null);
        if (intent.isSearch()) {
            intent.applyToCriteria();
            AiReply reply = replyForCurrentCriteria();
            store.save(pendingUid, AiMessage.FROM_AI, reply.text, reply.hotelIds);
        } else {
            store.save(pendingUid, AiMessage.FROM_AI, intent.clarification, new ArrayList<>());
        }
        requestId++;
        pendingText = null;
        state.setValue(State.IDLE);
    }

    private static AiReply replyForCurrentCriteria() {
        AiReply.Availability availability = AiReply.Availability.NO_DATES;
        if (SearchCriteria.hasDates()) {
            AvailabilityRepository.request(SearchCriteria.getCheckIn(), SearchCriteria.getCheckOut());
            availability = AvailabilityRepository.isReady(SearchCriteria.getCheckIn(), SearchCriteria.getCheckOut())
                    ? AiReply.Availability.CONFIRMED : AiReply.Availability.PENDING;
        }
        return AiReply.of(SearchCriteria.getLocation(), SearchCriteria.getAdults(), SearchCriteria.getChildren(),
                SearchCriteria.getPets(),
                HotelSearch.filter(HotelRepository.getSearchResults(), HotelSearch.current()),
                availability, HotelRepository.isSynced() && RoomRepository.isSynced());
    }

    private void fail(int id, Throwable error) {
        if (id != requestId) return;
        handler.removeCallbacksAndMessages(null);
        if (attempt == 0) {
            attempt = 1;
            Log.w(TAG, "Gemini falló (" + error.getClass().getSimpleName() + "); se reintenta una vez");
            send(RETRY_TIMEOUT_MS);
            return;
        }
        requestId++;
        Log.w(TAG, "Gemini no respondió: " + error.getClass().getSimpleName() + " - " + error.getMessage());
        state.setValue(State.ERROR);
    }

    private static String buildContext(@Nullable List<AiMessage> history) {
        StringBuilder context = new StringBuilder("Criterios actuales: ubicación=\"")
                .append(SearchCriteria.getLocation()).append("\", adultos=").append(SearchCriteria.getAdults())
                .append(", niños=").append(SearchCriteria.getChildren())
                .append(", mascotas=").append(SearchCriteria.getPets()).append(".\n");
        if (history != null && !history.isEmpty()) {
            context.append("Mensajes anteriores:\n");
            for (AiMessage m : history.subList(Math.max(0, history.size() - 6), history.size())) {
                context.append(m.isFromClient() ? "Cliente: " : "Asistente: ").append(m.getText()).append('\n');
            }
        }
        return context.toString();
    }

    @Override
    protected void onCleared() {
        requestId++;
        handler.removeCallbacksAndMessages(null);
    }
}
