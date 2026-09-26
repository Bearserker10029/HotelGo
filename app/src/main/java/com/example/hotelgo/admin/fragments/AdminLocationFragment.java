package com.example.hotelgo.admin.fragments;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.NearbyPlaceAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.model.NearbyPlace;

import java.util.Locale;

/** El admin registra la ubicación del hotel y los lugares históricos cercanos. */
public class AdminLocationFragment extends Fragment {

    private EditText etAddress;
    private EditText etLatitude;
    private EditText etLongitude;
    private RecyclerView rvPlaces;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_location, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AdminUi.bindTopBar(view, "Ubicación", AdminHotelRepository.getHotel().getName());

        etAddress = view.findViewById(R.id.etAddress);
        etLatitude = view.findViewById(R.id.etLatitude);
        etLongitude = view.findViewById(R.id.etLongitude);
        etAddress.setText(AdminHotelRepository.getAddress());
        etLatitude.setText(String.format(Locale.US, "%.4f", AdminHotelRepository.getLatitude()));
        etLongitude.setText(String.format(Locale.US, "%.4f", AdminHotelRepository.getLongitude()));

        view.findViewById(R.id.mapPreview).setOnClickListener(v -> openInMaps());
        view.findViewById(R.id.btnSaveLocation).setOnClickListener(v -> saveLocation());

        rvPlaces = view.findViewById(R.id.rvPlaces);
        rvPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        showPlaces();

        view.findViewById(R.id.btnAddPlace).setOnClickListener(v -> showAddPlaceDialog());
    }

    private void showPlaces() {
        rvPlaces.setAdapter(new NearbyPlaceAdapter(AdminHotelRepository.getPlaces(), place ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("Eliminar lugar")
                        .setMessage("¿Quitar \"" + place.getName() + "\" de los lugares cercanos?")
                        .setPositiveButton("Eliminar", (d, w) -> {
                            AdminHotelRepository.removePlace(place);
                            showPlaces();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show()));
    }

    private void saveLocation() {
        String address = etAddress.getText().toString().trim();
        Double lat = parse(etLatitude, -90, 90);
        Double lng = parse(etLongitude, -180, 180);
        if (TextUtils.isEmpty(address)) {
            etAddress.setError("Ingresa la dirección");
            return;
        }
        if (lat == null || lng == null) return;
        AdminHotelRepository.setLocation(address, lat, lng);
        Toast.makeText(requireContext(), "Ubicación guardada", Toast.LENGTH_SHORT).show();
    }

    @Nullable
    private static Double parse(EditText field, double min, double max) {
        try {
            double value = Double.parseDouble(field.getText().toString().trim());
            if (value < min || value > max) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException e) {
            field.setError("Valor entre " + (int) min + " y " + (int) max);
            return null;
        }
    }

    private void openInMaps() {
        Double lat = parse(etLatitude, -90, 90);
        Double lng = parse(etLongitude, -180, 180);
        if (lat == null || lng == null) return;
        String coords = lat + "," + lng;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:" + coords + "?q=" + coords)));
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=" + coords)));
        }
    }

    private void showAddPlaceDialog() {
        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_three_fields, null);
        ((TextView) form.findViewById(R.id.tvLabel1)).setText("NOMBRE DEL LUGAR");
        ((TextView) form.findViewById(R.id.tvLabel2)).setText("DESCRIPCIÓN");
        ((TextView) form.findViewById(R.id.tvLabel3)).setText("DISTANCIA AL HOTEL");
        EditText etName = form.findViewById(R.id.etField1);
        EditText etDescription = form.findViewById(R.id.etField2);
        EditText etDistance = form.findViewById(R.id.etField3);
        etName.setHint("Ej. Museo Inka");
        etName.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        etDescription.setHint("Ej. Colección de cerámica inca");
        etDescription.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        etDistance.setHint("Ej. 500 m");

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Nuevo lugar histórico")
                .setView(form)
                .setPositiveButton("Agregar", null)
                .setNegativeButton("Cancelar", null)
                .create();
        // Se valida antes de cerrar el diálogo
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String distance = etDistance.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError("Obligatorio");
                return;
            }
            if (distance.isEmpty()) {
                etDistance.setError("Obligatorio");
                return;
            }
            AdminHotelRepository.addPlace(new NearbyPlace(name, etDescription.getText().toString().trim(), distance));
            showPlaces();
            dialog.dismiss();
        }));
        dialog.show();
    }
}
