package com.example.hotelgo.ai;

import androidx.annotation.NonNull;

/** Interpreta un mensaje del cliente. La implementación real es {@link GeminiHotelAssistant}. */
public interface HotelAssistant {

    interface Callback {
        void onIntent(@NonNull SearchIntent intent);
        void onError(@NonNull Throwable error);
    }

    /** @param context criterios actuales y mensajes anteriores, para entender "mejor 4 adultos". */
    void interpret(@NonNull String message, @NonNull String context, @NonNull Callback callback);
}
