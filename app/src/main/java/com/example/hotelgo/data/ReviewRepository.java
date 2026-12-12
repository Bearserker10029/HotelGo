package com.example.hotelgo.data;

import android.util.Log;

import com.example.hotelgo.firestore.ResenaDto;
import com.example.hotelgo.model.Review;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Reseñas de los hoteles (colección "resenas" de Firestore). El cliente la escribe al hacer checkout, con foto
 * opcional; el hotel puede agregar su respuesta y todos los clientes la ven en el detalle del hotel.
 */
public final class ReviewRepository {

    private static final String TAG = "msg-test";
    public static final String COLECCION = "resenas";
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", new Locale("es", "PE"));

    private static final List<ResenaDto> all = new ArrayList<>();
    private static final List<Runnable> listeners = new CopyOnWriteArrayList<>();
    private static boolean started;
    private static com.google.firebase.firestore.ListenerRegistration registro;

    private ReviewRepository() {}

    /** Empieza a escuchar las reseñas (idempotente). */
    public static synchronized void init() {
        if (started) return;
        started = true;
        registro = FirebaseFirestore.getInstance().collection(COLECCION).addSnapshotListener((snapshot, error) -> {
            if (error != null || snapshot == null) {
                if (error != null) Log.w(TAG, "No se pudieron leer las reseñas", error);
                return;
            }
            List<ResenaDto> remote = snapshot.toObjects(ResenaDto.class);
            synchronized (ReviewRepository.class) {
                all.clear();
                all.addAll(remote);
                // Las más recientes primero
                all.sort((a, b) -> Long.compare(b.getCreadoEn(), a.getCreadoEn()));
            }
            for (Runnable listener : listeners) listener.run();
        });
    }

    /**
     * Deja de escuchar Firestore (al cerrar sesión las reglas exigen estar autenticado: el listener recibía
     * PERMISSION_DENIED) y permite volver a empezar con la próxima cuenta.
     */
    public static synchronized void detener() {
        if (registro != null) registro.remove();
        registro = null;
        started = false;

    }

    public static void addListener(Runnable listener) { listeners.add(listener); }
    public static void removeListener(Runnable listener) { listeners.remove(listener); }

    public static synchronized List<Review> getReviews(int hotelId) {
        List<Review> result = new ArrayList<>();
        int id = 1;
        for (ResenaDto dto : all) {
            if (dto.getHotelId() != hotelId) continue;
            String date = "";
            try {
                if (dto.getFecha() != null) date = LocalDate.parse(dto.getFecha()).format(MONTH);
            } catch (RuntimeException ignored) {
                // una fecha mal escrita no debe tumbar la lista
            }
            String author = dto.getAutor() != null && !dto.getAutor().trim().isEmpty() ? dto.getAutor() : "Huésped";
            Review review = new Review(id++, hotelId, author, dto.getCalificacion(), date,
                    dto.getEstancia() != null ? dto.getEstancia() : "", dto.getComentario() != null ? dto.getComentario() : "");
            review.setIsoDate(dto.getFecha());
            review.setPhoto(dto.getFoto());
            review.setHotelReply(dto.getRespuestaHotel());
            result.add(review);
        }
        return result;
    }

    /** Una reseña por estadía: el id del documento es el código de la reserva, así repetirla no la duplica. */
    public static void guardar(ResenaDto dto) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        dto.setClienteUid(user != null ? user.getUid() : null);
        dto.setCreadoEn(System.currentTimeMillis());
        dto.setFecha(LocalDate.now().toString());
        FirebaseFirestore.getInstance().collection(COLECCION).document(dto.getCodigo()).set(dto)
                .addOnSuccessListener(unused -> Log.d(TAG, "Reseña " + dto.getCodigo() + " guardada"))
                .addOnFailureListener(e -> Log.e(TAG, "No se pudo guardar la reseña " + dto.getCodigo(), e));
    }

    public static int[] getDistribution(List<Review> reviews) {
        int[] counts = new int[5];
        for (Review r : reviews) if (r.getRating() >= 1 && r.getRating() <= 5) counts[r.getRating() - 1]++;
        int[] percents = new int[5];
        for (int i = 0; i < 5; i++) percents[i] = reviews.isEmpty() ? 0 : Math.round(counts[i] * 100f / reviews.size());
        return percents;
    }
}
