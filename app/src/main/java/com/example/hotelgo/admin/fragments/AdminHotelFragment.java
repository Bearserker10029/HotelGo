package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.example.hotelgo.data.TaxiRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;
import com.example.hotelgo.model.MenuRow;
import com.example.hotelgo.model.TaxiService;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Pestaña "Mi hotel": acceso a la información del hotel y a la operación diaria. */
public class AdminHotelFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_hotel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Hotel hotel = AdminHotelRepository.getHotel();
        ((TextView) view.findViewById(R.id.tvAdminHotelName)).setText(hotel.getName());
        ((TextView) view.findViewById(R.id.tvAdminHotelAddress)).setText(AdminHotelRepository.getAddress());
        ((TextView) view.findViewById(R.id.tvAdminHotelRating)).setText(String.format(Locale.US,
                "★ %.1f • %d reseñas", hotel.getRating(), hotel.getReviews()));

        NavController nav = NavHostFragment.findNavController(this);

        int photos = AdminHotelRepository.getPhotos().size();
        int paidServices = 0;
        for (HotelService s : AdminHotelRepository.getServices()) {
            if (s.isPaid()) paidServices++;
        }

        bindMenu(view, R.id.rvInfoRows, Arrays.asList(
                new MenuRow(R.drawable.ic_location, "Ubicación y lugares cercanos",
                        AdminHotelRepository.getPlaces().size() + " lugares históricos registrados", 0,
                        () -> nav.navigate(R.id.action_adminHotelFragment_to_adminLocationFragment)),
                new MenuRow(R.drawable.ic_camera, "Fotos del hotel",
                        photos + " fotos" + (photos < AdminHotelRepository.MIN_PHOTOS
                                ? " • faltan " + (AdminHotelRepository.MIN_PHOTOS - photos) + " (mínimo 4)"
                                : " • mínimo 4 ✓"), 0,
                        () -> nav.navigate(R.id.action_adminHotelFragment_to_adminPhotosFragment)),
                new MenuRow(R.drawable.ic_gift, "Servicios",
                        AdminHotelRepository.getServices().size() + " servicios • " + paidServices + " con costo", 0,
                        () -> nav.navigate(R.id.action_adminHotelFragment_to_adminServicesFragment))));

        int activeTaxis = 0;
        for (TaxiService t : TaxiRepository.getHotelServices()) {
            if (!TaxiService.FINALIZADO.equals(t.getStatus())) activeTaxis++;
        }
        int chats = BookingRepository.getActive().size();

        bindMenu(view, R.id.rvOperationRows, Arrays.asList(
                new MenuRow(R.drawable.ic_chat_bubble, "Mensajes",
                        chats + " clientes con reserva activa", 0,
                        () -> nav.navigate(R.id.action_adminHotelFragment_to_adminConversationsFragment)),
                new MenuRow(R.drawable.ic_taxi, "Taxis al aeropuerto",
                        "Estado de los taxistas asignados", activeTaxis,
                        () -> nav.navigate(R.id.action_adminHotelFragment_to_adminTaxisFragment)),
                new MenuRow(R.drawable.ic_list, "Reporte de servicios adicionales",
                        "Ingresos por servicio, de menor a mayor", 0,
                        () -> nav.navigate(R.id.action_adminHotelFragment_to_adminServicesReportFragment))));
    }

    private void bindMenu(View root, int recyclerId, List<MenuRow> rows) {
        RecyclerView rv = root.findViewById(recyclerId);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new MenuRowAdapter(R.layout.item_menu_row, rows));
    }
}
