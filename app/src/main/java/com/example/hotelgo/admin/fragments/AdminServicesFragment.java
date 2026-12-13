package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.HotelServiceAdapter;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.HotelServiceRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/** Pestaña "Servicios": lo que ofrece el hotel (wifi, desayuno, spa…) y si tienen costo. */
public class AdminServicesFragment extends Fragment {

    private RecyclerView rv;
    private Runnable alMostrar;

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (alMostrar != null) HotelServiceRepository.removeListener(alMostrar);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_services, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // FIX: es una pestaña del ViewPager de Servicios/Reportes: no se dibuja barra superior propia

        NavController nav = NavHostFragment.findNavController(this);
        rv = view.findViewById(R.id.rvServices);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        alMostrar = () -> {
            if (!isAdded() || getView() == null) return;
            List<HotelService> services = new java.util.ArrayList<>(transfers());
            services.addAll(loadServices());
            rv.setAdapter(new HotelServiceAdapter(services, service -> {
                // Los traslados tienen su propio formulario: trayecto gratis, monto mínimo y precio
                if (service.getId() < 0) {
                    editTransfer(service.getId() == -1);
                    return;
                }
                Bundle args = new Bundle();
                args.putInt(AdminServiceFormFragment.ARG_SERVICE_ID, service.getId());
                nav.navigate(R.id.adminServiceFormFragment, args);
            }));
        };
        alMostrar.run();
        // Los servicios llegan de Firestore: la lista se vuelve a dibujar cuando cambian
        HotelServiceRepository.addListener(alMostrar);
        AdminHotelRepository.migrarServiciosLocales();

        // FAB "+ Nuevo servicio"
        FloatingActionButton fabAddService = view.findViewById(R.id.fabAddService);
        fabAddService.setOnClickListener(v -> nav.navigate(R.id.adminServiceFormFragment));
    }

    private void editTransfer(boolean pickup) {
        Hotel hotel = AdminHotelRepository.getHotel();
        if (hotel == null) return;
        View form = getLayoutInflater().inflate(R.layout.dialog_transfer, null);
        com.google.android.material.switchmaterial.SwitchMaterial free = form.findViewById(R.id.switchTransferFree);
        android.widget.EditText minimum = form.findViewById(R.id.etTaxiMinimum);
        android.widget.EditText price = form.findViewById(R.id.etTaxiPrice);
        free.setChecked(pickup ? hotel.isTaxiIda() : hotel.isTaxiVuelta());
        if (hotel.getTaxiMinAmount() > 0) minimum.setText(String.valueOf(hotel.getTaxiMinAmount()));
        if (hotel.getTaxiPrice() > 0) price.setText(String.valueOf(hotel.getTaxiPrice()));

        androidx.appcompat.app.AlertDialog dialog =
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                        .setTitle(pickup ? "Traslado al hotel" : "Traslado al aeropuerto")
                        .setView(form)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Guardar", null)
                        .show();
        // Se asigna después de mostrar para que un dato inválido no cierre el diálogo
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v -> {
            Double min = amount(minimum);
            Double fee = amount(price);
            if (min == null || fee == null) return;
            if (pickup) hotel.setTaxiIda(free.isChecked());
            else hotel.setTaxiVuelta(free.isChecked());
            hotel.setTaxiMinAmount(min);
            hotel.setTaxiPrice(fee);
            com.example.hotelgo.data.HotelRepository.savePolicies(hotel);
            android.widget.Toast.makeText(requireContext(), "Traslado guardado",
                    android.widget.Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            alMostrar.run();
        });
    }

    /** Monto escrito (vacío = 0), o null si no es válido. */
    private static Double amount(android.widget.EditText field) {
        String text = field.getText().toString().trim().replace(',', '.');
        if (text.isEmpty()) return 0.0;
        try {
            double value = Double.parseDouble(text);
            if (value >= 0 && value <= 100000) return value;
        } catch (NumberFormatException ignored) {
        }
        field.setError("Ingresa un monto válido");
        return null;
    }

    private List<HotelService> transfers() {
        List<HotelService> result = new java.util.ArrayList<>();
        Hotel hotel = AdminHotelRepository.getHotel();
        if (hotel == null) return result;
        for (boolean pickup : new boolean[]{true, false}) {
            boolean free = pickup ? hotel.isTaxiIda() : hotel.isTaxiVuelta();
            double price = hotel.getTaxiPrice();
            String description = free && hotel.getTaxiMinAmount() > 0
                    ? String.format(java.util.Locale.US, "Gratis desde S/ %,.2f de reserva. Toca para configurar",
                            hotel.getTaxiMinAmount())
                    : "Taxi con conductor de HotelGo. Toca para configurar";
            HotelService service = new HotelService(pickup ? -1 : -2,
                    pickup ? "Traslado al hotel" : "Traslado al aeropuerto", description, price, price > 0,
                    R.drawable.ic_taxi, 0);
            if (!free && price <= 0) service.setBadge("Sin activar");
            result.add(service);
        }
        return result;
    }

    private List<HotelService> loadServices() {
        AdminHotelRepository.initServices(requireContext());
        List<HotelService> services = new java.util.ArrayList<>(AdminHotelRepository.getServices());
        // Los traslados guardados antes como servicio suelto ya salen arriba
        services.removeIf(s -> HotelServiceRepository.isTransferName(s.getName()));
        return services;
    }
}