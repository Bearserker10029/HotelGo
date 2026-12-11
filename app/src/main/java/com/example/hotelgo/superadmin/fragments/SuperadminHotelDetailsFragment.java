package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import java.io.FileWriter;
import java.io.IOException;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.SuperadminReservationAdapter;
import com.example.hotelgo.data.SuperadminHotelRepository;
import com.example.hotelgo.data.SuperadminReservationRepository;
import com.example.hotelgo.data.UserRepository;
import com.example.hotelgo.model.User;
import com.example.hotelgo.firestore.HotelFirestore;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.model.SuperadminReservation;
import com.example.hotelgo.superadmin.ChipFilter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class SuperadminHotelDetailsFragment extends Fragment {

    public static final String ARG_HOTEL_ID = "hotelId";

    // Estado de cada chip, en el orden del layout: Todas, Confirmadas, Pendientes, Canceladas
    private static final String[] ESTADOS = {
            null,
            SuperadminReservation.STATUS_CONFIRMED,
            SuperadminReservation.STATUS_PENDING,
            SuperadminReservation.STATUS_CANCELLED
    };

    private static final String TAG = "SuperadminHotelDetail";

    private int hotelId;
    private int chipSeleccionado = 0;
    private RecyclerView rvReservations;
    private EditText etSearch;

    public static Bundle args(int hotelId) {
        Bundle args = new Bundle();
        args.putInt(ARG_HOTEL_ID, hotelId);
        return args;
    }

    private final ActivityResultLauncher<Intent> crearDocumentoLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null
                        || result.getData().getData() == null) {
                    return;
                }
                escribirReporteEnDocumento(result.getData().getData());
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_hotel_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Hotel tocado en la lista
        hotelId = getArguments() != null ? getArguments().getInt(ARG_HOTEL_ID, 1) : 1;
        SuperadminHotel hotel = SuperadminHotelRepository.findById(hotelId);
        if (hotel == null) {
            Navigation.findNavController(view).navigateUp(); return;
        }

        ((TextView) view.findViewById(R.id.tvHotelName)).setText(hotel.getNombre());
        String valoracion = hotel.getValoracion() > 0
                ? String.format(Locale.US, "%.1f★", hotel.getValoracion())
                : "Sin valoraciones";
        ((TextView) view.findViewById(R.id.tvHotelSubtitle)).setText(
                hotel.getCiudad() + " • " + hotel.getHabitaciones() + " hab. • " + valoracion);
        renderStats(view, hotel.getHabitaciones());

        // Administrador asignado (la relación vive en el admin: hotelAsignado = nombre del hotel)
        User admin = UserRepository.adminDeHotel(hotel);
        ((TextView) view.findViewById(R.id.tvHotelAdmin)).setText(
                admin != null ? "Admin: " + admin.getNombre() : "Sin administrador asignado");

        // Editar nombre y administrador
        view.findViewById(R.id.btnEditHotel).setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_hotelDetails_to_editHotel,
                        SuperadminEditHotelFragment.args(hotelId)));

        // Lab 6: get() del documento hoteles/{id} y toObject(); si llega, se muestran los datos de Firestore
        HotelFirestore.obtener(hotelId, remoto -> {
            if (remoto == null || !isAdded() || getView() == null) return;
            ((TextView) view.findViewById(R.id.tvHotelName)).setText(remoto.getNombre());
            String val = remoto.getValoracion() > 0
                    ? String.format(Locale.US, "%.1f★", remoto.getValoracion())
                    : "Sin valoraciones";
            ((TextView) view.findViewById(R.id.tvHotelSubtitle)).setText(
                    remoto.getCiudad() + " • " + remoto.getHabitaciones() + " hab. • " + val);
            renderStats(view, remoto.getHabitaciones());
        });

        // Volver a la lista de hoteles
        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        // Acción del botón flotante "Extraer Reporte"
        view.findViewById(R.id.btnExtractReport).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TITLE, "reporte_" + hotel.getNombre().toLowerCase().replaceAll("\\s+", "_") + ".txt");
            crearDocumentoLauncher.launch(intent);
        });

        // Configuración del RecyclerView de reservas (solo las de este hotel)
        rvReservations = view.findViewById(R.id.rvSuperadminReservations);
        rvReservations.setLayoutManager(new LinearLayoutManager(requireContext()));
        etSearch = view.findViewById(R.id.etSearch);

        // Chips Todas / Confirmadas / Pendientes / Canceladas y buscador por huésped o código
        ChipFilter.bindChips(view.findViewById(R.id.layoutFilterChips), chipSeleccionado, index -> {
            chipSeleccionado = index;
            mostrarReservas();
        });
        ChipFilter.bindSearch(etSearch, this::mostrarReservas);
        mostrarReservas();
    }

    /** Llegan reservas nuevas o cambia un estado en Firestore: la lista se repinta sola. */
    private final Runnable onReservasChanged = () -> {
        View v = getView();
        if (v != null) v.post(() -> { if (isResumed()) mostrarReservas(); });
    };

    @Override
    public void onResume() {
        super.onResume();
        SuperadminReservationRepository.addListener(onReservasChanged);
        mostrarReservas();
    }

    @Override
    public void onPause() {
        super.onPause();
        SuperadminReservationRepository.removeListener(onReservasChanged);
    }

    private void mostrarReservas() {
        List<SuperadminReservation> reservas = SuperadminReservationRepository.filter(hotelId,
                etSearch.getText().toString(), ESTADOS[chipSeleccionado]);
        rvReservations.setAdapter(new SuperadminReservationAdapter(
                reservas,
                requireContext(),
                reservation -> Toast.makeText(requireContext(), "Reserva: " + reservation.getReservationCode(), Toast.LENGTH_SHORT).show()
        ));
        // Distingue "el hotel no tiene reservas" de "el filtro no encontró nada"
        boolean sinReservas = SuperadminReservationRepository.getByHotel(hotelId).isEmpty();
        ChipFilter.showEmpty(rvReservations, requireView().findViewById(R.id.tvEmpty), reservas.size(),
                sinReservas ? "Este hotel aún no tiene reservas." : "Ninguna reserva coincide con el filtro.");
    }
    /**
     * El texto se arma recién al volver del selector a partir del hotel (hotelId viene de los argumentos),
     * así el reporte no se pierde si la pantalla se recreó mientras el selector estaba abierto.
     */
    private String construirReporte(SuperadminHotel hotel) {
        SimpleDateFormat formato = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        formato.setTimeZone(TimeZone.getTimeZone("America/Lima"));
        return "====================================\n"
                + "REPORTE DETALLADO - HOTELGO\n"
                + "====================================\n\n"
                + "Hotel: " + hotel.getNombre() + "\n"
                + "Ciudad: " + hotel.getCiudad() + "\n"
                + "Habitaciones: " + hotel.getHabitaciones() + "\n"
                + periodos(hotel.getId())
                + "Generado el: " + formato.format(new Date()) + "\n";
    }

    private static java.time.LocalDate hoy() {
        return java.time.LocalDate.now(java.time.ZoneId.of("America/Lima"));
    }

    /** Reservas, ocupación de hoy y ventas del mes calculadas con las reservas reales del hotel. */
    private void renderStats(View view, int habitaciones) {
        com.example.hotelgo.data.SuperadminReservationRepository.Totals mes =
                com.example.hotelgo.data.SuperadminReservationRepository.totals(hotelId, hoy().toString().substring(0, 7));
        int estadias = com.example.hotelgo.data.SuperadminReservationRepository.staysOn(hotelId, hoy());
        int ocupacion = habitaciones > 0 ? Math.min(100, estadias * 100 / habitaciones) : 0;
        ((TextView) view.findViewById(R.id.tvStatReservas)).setText(String.valueOf(mes.count));
        ((TextView) view.findViewById(R.id.tvStatOcupacion)).setText(ocupacion + "%");
        ((TextView) view.findViewById(R.id.tvStatIngreso)).setText(String.format(Locale.US, "S/ %,.0f", mes.sales));
    }

    private static String periodos(int id) {
        String dia = hoy().toString();
        StringBuilder texto = new StringBuilder();
        String[][] periodos = {{"Hoy", dia}, {"Este mes", dia.substring(0, 7)}, {"Este año", dia.substring(0, 4)}};
        for (String[] periodo : periodos) {
            com.example.hotelgo.data.SuperadminReservationRepository.Totals t =
                    com.example.hotelgo.data.SuperadminReservationRepository.totals(id, periodo[1]);
            texto.append(String.format(Locale.US, "%s: %d reservas, ventas S/ %.2f\n", periodo[0], t.count, t.sales));
        }
        return texto.toString();
    }

    private void escribirReporteEnDocumento(Uri uri) {
        if (!isAdded()) return;
        SuperadminHotel hotel = SuperadminHotelRepository.findById(hotelId);

        // "wt": si se elige un archivo existente, se reemplaza su contenido completo
        try (ParcelFileDescriptor pfd = requireContext().getContentResolver().openFileDescriptor(uri, "wt")) {
            if (pfd == null) {
                Toast.makeText(requireContext(), "No se pudo abrir el archivo", Toast.LENGTH_SHORT).show();
                return;
            }
            try (FileWriter writer = new FileWriter(pfd.getFileDescriptor())) {
                writer.write(construirReporte(hotel));
            }
            Toast.makeText(requireContext(), "Reporte de " + hotel.getNombre() + " exportado con éxito", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Log.e(TAG, "Error exportando reporte", e);
            Toast.makeText(requireContext(), "No se pudo guardar el archivo", Toast.LENGTH_SHORT).show();
        }
    }
}
