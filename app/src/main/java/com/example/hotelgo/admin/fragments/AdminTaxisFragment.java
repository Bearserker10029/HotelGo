package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.AdminTaxiAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.network.ApiClient;
import com.example.hotelgo.network.ViajeMapper;
import com.example.hotelgo.network.dto.ViajeDto;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

/**
 * El admin ve si el huésped ya tiene taxista asignado, si está en camino o si llegó al destino. Todo sale de
 * la API REST de la web de gestión de taxistas (la app nunca toca su base de datos): GET /api/viajes y se
 * dejan solo los viajes que salen de este hotel. Cada viaje lleva el código HG de la reserva.
 */
public class AdminTaxisFragment extends Fragment {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_list_screen, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AdminUi.bindTopBar(view, "Taxis al aeropuerto", "Servicio gratuito para huéspedes");

        TextView note = view.findViewById(R.id.tvListNote);
        note.setVisibility(View.VISIBLE);
        note.setText("Los datos del taxista y su estado vienen del sistema de gestión de taxistas (API REST).");

        RecyclerView rv = view.findViewById(R.id.rvList);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new AdminTaxiAdapter(new ArrayList<>()));
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        Hotel hotel = AdminHotelRepository.getHotel();
        if (hotel == null) {
            mostrar(new ArrayList<>(), "Aún no tienes un hotel asignado.");
            return;
        }
        String hotelName = hotel.getName();
        executor.execute(() -> {
            List<TaxiService> servicios = new ArrayList<>();
            String error = null;
            try {
                Response<List<ViajeDto>> r = ApiClient.taxiApi().listarViajes(null, null).execute();
                if (r.isSuccessful() && r.body() != null) {
                    for (ViajeDto dto : r.body()) {
                        if (dto.hotelNombre != null && dto.hotelNombre.trim().equalsIgnoreCase(hotelName.trim())) {
                            servicios.add(ViajeMapper.desdeDto(dto));
                        }
                    }
                } else {
                    error = "El servicio de taxis respondió con error (HTTP " + r.code() + "). Inténtalo más tarde.";
                }
            } catch (IOException e) {
                // El plan pide avisar sin afectar el resto de la app si la API de taxistas no está disponible
                error = "El servicio de taxis no está disponible en este momento. Las reservas siguen funcionando.";
            }
            String finalError = error;
            main.post(() -> mostrar(servicios, finalError != null ? finalError
                    : "No hay taxis solicitados por huéspedes de este hotel."));
        });
    }

    private void mostrar(List<TaxiService> servicios, String mensajeVacio) {
        View view = getView();
        if (view == null) return;
        RecyclerView rv = view.findViewById(R.id.rvList);
        rv.setAdapter(new AdminTaxiAdapter(servicios));
        TextView empty = view.findViewById(R.id.tvListEmpty);
        empty.setText(mensajeVacio);
        empty.setVisibility(servicios.isEmpty() ? View.VISIBLE : View.GONE);
        rv.setVisibility(servicios.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
