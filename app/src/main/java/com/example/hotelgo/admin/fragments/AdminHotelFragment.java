package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.MenuRowAdapter;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.HotelServiceRepository;
import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;
import com.example.hotelgo.model.MenuRow;
import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.util.ImageLoader;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Pestaña "Mi hotel": acceso a la información del hotel y a la operación diaria. */
public class AdminHotelFragment extends Fragment {

    private final Runnable alCambiarDatos = this::pintar;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_hotel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        pintar();
        // Los servicios y el hotel llegan de Firestore después de abrir la pantalla
        HotelServiceRepository.addListener(alCambiarDatos);
        HotelRepository.addListener(alCambiarDatos);
    }

    @Override
    public void onResume() {
        super.onResume();
        AdminHotelRepository.migrarServiciosLocales(); // sube a Firestore los servicios que solo estaban en el celular
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        HotelServiceRepository.removeListener(alCambiarDatos);
        HotelRepository.removeListener(alCambiarDatos);
    }

    private void pintar() {
        View view = getView();
        if (view == null || !isAdded()) return;

        Hotel hotel = AdminHotelRepository.getHotel();
        // La misma foto que ve el cliente (imagenUrl del hotel en Firestore)
        ImageLoader.show((ImageView) view.findViewById(R.id.imgAdminHotel),
                hotel != null ? hotel.getImageUrl() : null, ImageLoader.MAX_PX_GRANDE);
        ((TextView) view.findViewById(R.id.tvAdminHotelName)).setText(hotel != null ? hotel.getName() : "Sin hotel asignado");
        ((TextView) view.findViewById(R.id.tvAdminHotelAddress)).setText(AdminHotelRepository.getAddress());
        ((TextView) view.findViewById(R.id.tvAdminHotelRating)).setText(hotel != null ? String.format(Locale.US,
                "★ %.1f • %d reseñas", hotel.getRating(), hotel.getReviews()) : "Sin valoraciones");

        NavController nav = NavHostFragment.findNavController(this);

        List<HotelService> servicios = AdminHotelRepository.getServices();
        int paidServices = 0;
        for (HotelService s : servicios) {
            if (s.isPaid()) paidServices++;
        }

        String descripcion = hotel != null ? hotel.getDescription().trim() : "";
        bindMenu(view, R.id.rvInfoRows, Arrays.asList(
                new MenuRow(R.drawable.ic_description_24, "Descripción y teléfono",
                        (descripcion.isEmpty() ? "Aún no tiene descripción: los clientes no la verán"
                                : descripcion)
                                + (hotel != null && !hotel.getPhone().isEmpty() ? "\nTel. " + hotel.getPhone()
                                : "\nSin teléfono registrado"), 0,
                        () -> nav.navigate(R.id.adminDescriptionFragment)),
                // Servicios y su reporte de ingresos son las dos pestañas de un mismo destino
                new MenuRow(R.drawable.ic_gift, "Servicios",
                        servicios.size() + " servicios • " + paidServices + " con costo • Reportes", 0,
                        // FIX: navegación por id de destino (robusta desde el ViewPager2)
                        () -> nav.navigate(R.id.adminServicesHostFragment)),
                new MenuRow(R.drawable.ic_person, "Políticas y accesibilidad",
                        "Mascotas, niños, discapacidad y condiciones del taxi", 0,
                        () -> nav.navigate(R.id.adminPoliciesFragment))));

        int activeTaxis = 0;
        for (TaxiService t : TaxiRepository.getHotelServices()) {
            if (!TaxiService.FINALIZADO.equals(t.getStatus())) activeTaxis++;
        }
        int chats = BookingRepository.getActive().size();

        bindMenu(view, R.id.rvOperationRows, Arrays.asList(
                new MenuRow(R.drawable.ic_chat_bubble, "Mensajes",
                        chats + " clientes con reserva activa", 0,
                        // FIX: navegación por id de destino
                        () -> nav.navigate(R.id.adminConversationsFragment)),
                new MenuRow(R.drawable.ic_taxi, "Taxis al aeropuerto",
                        "Estado de los taxistas asignados", activeTaxis,
                        // FIX: navegación por id de destino
                        () -> nav.navigate(R.id.adminTaxisFragment)),
                new MenuRow(R.drawable.ic_calendar, "Calendario de ocupación",
                        "Habitaciones libres y ocupadas de cada día", 0,
                        () -> nav.navigate(R.id.adminCalendarFragment)),
                new MenuRow(R.drawable.ic_bar_chart_24, "Estadísticas",
                        "Ocupación, ingresos y valoración por mes", 0,
                        () -> nav.navigate(R.id.adminStatsFragment)),
                new MenuRow(R.drawable.ic_trending_up_24, "Precios por temporada",
                        "Tarifa alta en Fiestas Patrias, Inti Raymi...", 0,
                        () -> nav.navigate(R.id.adminSeasonsFragment))));
    }

    private void bindMenu(View root, int recyclerId, List<MenuRow> rows) {
        RecyclerView rv = root.findViewById(recyclerId);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new MenuRowAdapter(R.layout.item_menu_row, rows));
    }
}
