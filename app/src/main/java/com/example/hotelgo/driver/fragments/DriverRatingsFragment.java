package com.example.hotelgo.driver.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.DriverReviewAdapter;
import com.example.hotelgo.data.DriverReviewRepository;

public class DriverRatingsFragment extends Fragment {

    public DriverRatingsFragment() {}

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.driver_ratings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rvReviews = view.findViewById(R.id.rvReviews);
        rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReviews.setAdapter(new DriverReviewAdapter(DriverReviewRepository.getAll()));

        bindSummary(view, 0f);
        cargarPromedioRemoto(view);
        cargarComentariosRemotos(view, rvReviews);
    }

    /**
     * Comentarios reales del taxista (GET api/taxistas/{id}/calificaciones). Si la web no ofrece ese endpoint
     * (404/405) o no hay conexión, la lista queda como está y solo se ve el promedio.
     */
    private void cargarComentariosRemotos(@NonNull View view, @NonNull RecyclerView rv) {
        final android.content.Context app = requireContext().getApplicationContext();
        new Thread(() -> {
            try {
                long id = com.example.hotelgo.data.local.DriverPreferences.getTaxistaId(app);
                if (id <= 0) return;
                retrofit2.Response<java.util.List<com.example.hotelgo.network.dto.CalificacionDto>> r =
                        com.example.hotelgo.network.ApiClient.taxiApi().listarCalificaciones(id).execute();
                android.util.Log.i("DriverRatings", "GET calificaciones -> " + r.code());
                if (!r.isSuccessful() || r.body() == null) return;
                java.util.List<com.example.hotelgo.model.DriverReview> lista = new java.util.ArrayList<>();
                for (com.example.hotelgo.network.dto.CalificacionDto c : r.body()) {
                    if (c.puntuacion == null) continue;
                    lista.add(new com.example.hotelgo.model.DriverReview("Pasajero",
                            c.referenciaServicio != null ? c.referenciaServicio : "Servicio",
                            c.puntuacion, c.comentario != null ? c.comentario : "",
                            fechaCorta(c.fecha), "Aeropuerto"));
                }
                DriverReviewRepository.setAll(lista);
                view.post(() -> {
                    if (!isAdded()) return;
                    rv.setAdapter(new DriverReviewAdapter(DriverReviewRepository.getAll()));
                    bindSummary(view, 0f);
                });
            } catch (Exception ignored) { }
        }).start();
    }

    /** "2026-12-12T15:04:05.123" → "12 dic 2026"; si no se puede leer, se devuelve tal cual. */
    private static String fechaCorta(String iso) {
        if (iso == null || iso.length() < 10) return "";
        try {
            return java.time.LocalDate.parse(iso.substring(0, 10)).format(java.time.format.DateTimeFormatter
                    .ofPattern("d MMM yyyy", new java.util.Locale("es", "PE")));
        } catch (Exception e) {
            return iso;
        }
    }

    /** Promedio real del taxista en la web (GET api/taxistas/{id}.valoracionPromedio). */
    private void cargarPromedioRemoto(@NonNull View view) {
        final android.content.Context app = requireContext().getApplicationContext();
        new Thread(() -> {
            try {
                long id = com.example.hotelgo.data.local.DriverPreferences.getTaxistaId(app);
                if (id <= 0) return;
                retrofit2.Response<com.example.hotelgo.network.dto.TaxistaDto> r =
                        com.example.hotelgo.network.ApiClient.taxiApi().obtenerTaxista(id).execute();
                if (!r.isSuccessful() || r.body() == null || r.body().valoracionPromedio == null) return;
                final float promedio = r.body().valoracionPromedio.floatValue();
                view.post(() -> { if (isAdded()) bindSummary(view, promedio); });
            } catch (Exception ignored) { }
        }).start();
    }

    /**
     * Resumen calculado con las calificaciones reales del repositorio. Sin calificaciones no se inventa
     * ningún número: puntaje en 0.0, barras vacías y el texto "Sin calificaciones todavía".
     */
    private void bindSummary(@NonNull View view, float promedioRemoto) {
        int total = DriverReviewRepository.getTotal();
        float average = total > 0 ? DriverReviewRepository.getAverage() : promedioRemoto;
        int[] distribution = DriverReviewRepository.getDistribution(); // índice 0 = 5 estrellas

        ((TextView) view.findViewById(R.id.tvBigScore)).setText(String.format(java.util.Locale.US, "%.1f", average));
        ((TextView) view.findViewById(R.id.tvTotalReviews)).setText(total == 0
                ? (average > 0 ? "Promedio de tus viajes" : "Sin calificaciones todavía")
                : "Basado en " + total + (total == 1 ? " viaje" : " viajes"));

        // Estrellas del encabezado: llenas hasta el promedio redondeado, el resto en gris
        LinearLayout stars = view.findViewById(R.id.llHeroStars);
        stars.removeAllViews();
        int filled = Math.round(average);
        float density = getResources().getDisplayMetrics().density;
        for (int i = 1; i <= 5; i++) {
            ImageView star = new ImageView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (18 * density), (int) (18 * density));
            if (i > 1) lp.setMarginStart((int) (2 * density));
            star.setLayoutParams(lp);
            star.setImageResource(R.drawable.ic_star);
            star.setImageTintList(android.content.res.ColorStateList.valueOf(ContextCompat.getColor(requireContext(),
                    i <= filled ? R.color.hg_gold_light : R.color.hg_divider)));
            stars.addView(star);
        }

        // Barras proporcionales al total; el ancho se fija cuando ya se conoce el de la barra gris
        int[] barIds = {R.id.barStar5, R.id.barStar4, R.id.barStar3, R.id.barStar2, R.id.barStar1};
        int[] countIds = {R.id.tvCountStar5, R.id.tvCountStar4, R.id.tvCountStar3, R.id.tvCountStar2, R.id.tvCountStar1};
        for (int i = 0; i < 5; i++) {
            final int count = distribution[i];
            ((TextView) view.findViewById(countIds[i])).setText(String.valueOf(count));
            View bar = view.findViewById(barIds[i]);
            View track = (View) bar.getParent();
            track.post(() -> {
                ViewGroup.LayoutParams lp = bar.getLayoutParams();
                lp.width = total == 0 ? 0 : Math.round(track.getWidth() * (count / (float) total));
                bar.setLayoutParams(lp);
            });
        }
    }
}
