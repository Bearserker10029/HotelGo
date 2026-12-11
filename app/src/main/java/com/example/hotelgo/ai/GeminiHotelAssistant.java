package com.example.hotelgo.ai;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerationConfig;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.type.Schema;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Firebase AI Logic con la Gemini Developer API. Único lugar donde se configura el modelo. */
public final class GeminiHotelAssistant implements HotelAssistant {

    public static final String MODEL = "gemini-3.8-flash";
    private static final String TAG = "GeminiHotelAssistant";

    private static final String INSTRUCTIONS =
            "Eres el intérprete de búsquedas de la app de hoteles HotelGo (Perú). Convierte el último mensaje del "
            + "cliente en filtros JSON. No recomiendes ni nombres hoteles, precios ni disponibilidad.\n"
            + "Reglas:\n"
            + "- intent=\"search\" si pide o ajusta una búsqueda de hoteles (también pedidos genéricos como "
            + "\"recomiéndame un hotel\").\n"
            + "- intent=\"clarify\" si el mensaje es ambiguo, contradictorio o no trata de buscar hoteles; escribe en "
            + "clarification una pregunta breve en español con un ejemplo.\n"
            + "- Incluye SOLO los campos que el último mensaje menciona; omite los demás.\n"
            + "- \"sin niños\" es children=0; \"sin mascotas\" o \"quita la mascota\" es pets=0.\n"
            + "- location: solo el nombre corto del distrito, ciudad o zona, sin país ni ciudad adicional (\"Santiago de Surco, Lima\" es \"Surco\"). Usa \"*\" solo si pide buscar en cualquier lugar.\n"
            + "- sort: best_rated (mejor valorados), price_asc (más baratos) o price_desc (más caros).\n";

    private final GenerativeModelFutures model;

    public GeminiHotelAssistant() {
        Map<String, Schema> fields = new LinkedHashMap<>();
        fields.put("intent", Schema.enumeration(Arrays.asList(SearchIntent.SEARCH, SearchIntent.CLARIFY)));
        fields.put("location", Schema.str());
        fields.put("adults", Schema.numInt());
        fields.put("children", Schema.numInt());
        fields.put("pets", Schema.numInt());
        fields.put("sort", Schema.enumeration(Arrays.asList("best_rated", "price_asc", "price_desc")));
        fields.put("clarification", Schema.str());

        GenerationConfig.Builder config = new GenerationConfig.Builder();
        config.responseMimeType = "application/json";
        config.responseSchema = Schema.obj(fields,
                Arrays.asList("location", "adults", "children", "pets", "sort", "clarification"));

        GenerativeModel generativeModel = FirebaseAI.getInstance(GenerativeBackend.googleAI())
                .generativeModel(MODEL, config.build());
        model = GenerativeModelFutures.from(generativeModel);
    }

    @Override
    public void interpret(@NonNull String message, @NonNull String context, @NonNull Callback callback) {
        Content prompt = new Content.Builder()
                .addText(INSTRUCTIONS + "\n" + context + "\nÚltimo mensaje del cliente: " + message)
                .build();
        ListenableFuture<GenerateContentResponse> future = model.generateContent(prompt);
        Futures.addCallback(future, new FutureCallback<GenerateContentResponse>() {
            @Override
            public void onSuccess(GenerateContentResponse response) {
                try {
                    SearchIntent intent = SearchIntent.parse(response.getText());
                    Log.i(TAG, "Respuesta de Gemini (" + MODEL + "): " + response.getText());
                    callback.onIntent(intent);
                } catch (Exception e) {
                    callback.onError(e);
                }
            }

            @Override
            public void onFailure(@NonNull Throwable t) {
                callback.onError(t);
            }
        }, MoreExecutors.directExecutor());
    }
}
