package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import androidx.core.content.ContextCompat;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.NearbyPlaceAdapter;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.map.HotelMap;
import com.example.hotelgo.map.MapConfig;
import com.example.hotelgo.model.NearbyPlace;

import org.maplibre.android.maps.MapView;

import java.util.Locale;

/** Pestaña "Ubicación" de Mi hotel: dirección, coordenadas y lugares cercanos. */
public class AdminLocationFragment extends Fragment {

    private EditText etAddress;
    private EditText etLatitude;
    private EditText etLongitude;
    private RecyclerView rvPlaces;
    private HotelMap hotelMap;
    /** Se ve el barrio y las calles de alrededor (15 era tan cerca que no se reconocía nada). */
    private static final double ZOOM_HOTEL = 12.5;
    /** true cuando el admin ya escribió o tocó el mapa: la ubicación que llega de Firestore no pisa su edición. */
    private boolean tocado;
    private final Runnable alLlegarHotel = this::cargarDesdeHotel;
    private Runnable alCambiarLugares;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        MapConfig.init(requireContext()); // MapView exige MapLibre inicializado ANTES de inflar el layout
        return inflater.inflate(R.layout.admin_location, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // FIX: es una pestaña del ViewPager de Mi hotel: no se dibuja barra superior propia

        etAddress = view.findViewById(R.id.etAddress);
        etLatitude = view.findViewById(R.id.etLatitude);
        etLongitude = view.findViewById(R.id.etLongitude);
        cargarCampos();
        // El hotel llega de Firestore después de abrir la pantalla: se vuelve a llenar cuando llegue
        HotelRepository.addListener(alLlegarHotel);

        setupMap(view, savedInstanceState);
        view.findViewById(R.id.btnSaveLocation).setOnClickListener(v -> saveLocation());

        rvPlaces = view.findViewById(R.id.rvPlaces);
        rvPlaces.setLayoutManager(new LinearLayoutManager(requireContext()));
        showPlaces();
        // Los lugares llegan de Firestore: la lista se vuelve a dibujar cuando cambian
        alCambiarLugares = this::showPlaces;
        com.example.hotelgo.data.NearbyPlaceRepository.addListener(alCambiarLugares);

        view.findViewById(R.id.btnAddPlace).setOnClickListener(v -> showAddPlaceDialog());
    }

    /**
     * Mapa interactivo: tocar fija la ubicación del hotel (rellena latitud y longitud) y escribir las
     * coordenadas mueve el marcador. El Guardar de siempre sigue usando los campos.
     */
    private void setupMap(View view, @Nullable Bundle savedInstanceState) {
        MapView mapView = view.findViewById(R.id.mapView);
        HotelMap.claimTouchesFromParent(mapView); // la pestaña vive en un ViewPager y un ScrollView
        HotelMap.attach(mapView, getViewLifecycleOwner(), savedInstanceState, map -> {
            hotelMap = map;
            drawHotelMarker(true);
            map.setOnTap((lat, lng) -> {
                tocado = true;
                etLatitude.setText(String.format(Locale.US, "%.6f", lat));
                etLongitude.setText(String.format(Locale.US, "%.6f", lng));
                etLatitude.setError(null);
                etLongitude.setError(null);
                drawHotelMarker(false);
            });
        });
        TextWatcher redraw = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (etLatitude.hasFocus() || etLongitude.hasFocus()) tocado = true;
                drawHotelMarker(false);
            }
        };
        etLatitude.addTextChangedListener(redraw);
        etLongitude.addTextChangedListener(redraw);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        HotelRepository.removeListener(alLlegarHotel);
        if (alCambiarLugares != null) {
            com.example.hotelgo.data.NearbyPlaceRepository.removeListener(alCambiarLugares);
        }
        hotelMap = null;
    }

    /** Llena dirección y coordenadas con la ubicación del hotel; sin ubicación los campos quedan vacíos. */
    private void cargarCampos() {
        double lat = AdminHotelRepository.getLatitude();
        double lng = AdminHotelRepository.getLongitude();
        etAddress.setText(AdminHotelRepository.getAddress());
        boolean sinUbicacion = lat == 0 && lng == 0;
        etLatitude.setText(sinUbicacion ? "" : String.format(Locale.US, "%.6f", lat));
        etLongitude.setText(sinUbicacion ? "" : String.format(Locale.US, "%.6f", lng));
    }

    private void cargarDesdeHotel() {
        if (!isAdded() || getView() == null || tocado) return;
        cargarCampos();
        drawHotelMarker(true);
    }

    /** Pone el marcador en las coordenadas escritas; si no son válidas no toca el mapa. */
    private void drawHotelMarker(boolean centerCamera) {
        if (hotelMap == null) return;
        try {
            String textoLat = etLatitude.getText().toString().trim();
            String textoLng = etLongitude.getText().toString().trim();
            if (textoLat.isEmpty() && textoLng.isEmpty()) {
                // Sin ubicación todavía: se muestra el Perú en vez del océano en (0, 0)
                hotelMap.hidePoint("hotel");
                if (centerCamera) hotelMap.moveTo(-9.19, -75.0, 4.5);
                return;
            }
            double lat = Double.parseDouble(textoLat);
            double lng = Double.parseDouble(textoLng);
            if (lat < -90 || lat > 90 || lng < -180 || lng > 180) return;
            hotelMap.setPoint("hotel", ContextCompat.getColor(requireContext(), R.color.hg_gold_dark), 11f, lat, lng);
            if (centerCamera) hotelMap.moveTo(lat, lng, ZOOM_HOTEL);
        } catch (NumberFormatException ignored) {
            // mientras se escribe el valor puede estar incompleto ("-", "")
        }
    }

    private void showPlaces() {
        if (!isAdded() || getView() == null) return;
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

        String currentAddress = AdminHotelRepository.getAddress();
        String currentLatitude = String.format(Locale.US, "%.6f", AdminHotelRepository.getLatitude());
        String currentLongitude = String.format(Locale.US, "%.6f", AdminHotelRepository.getLongitude());
        String newLatitude = etLatitude.getText().toString().trim();
        String newLongitude = etLongitude.getText().toString().trim();
        android.content.Context context = requireContext();

        java.util.List<com.example.hotelgo.util.SensitiveChangeDialog.Row> rows = java.util.Arrays.asList(
                new com.example.hotelgo.util.SensitiveChangeDialog.Row("Dirección", currentAddress, address),
                new com.example.hotelgo.util.SensitiveChangeDialog.Row("Latitud", currentLatitude, newLatitude),
                new com.example.hotelgo.util.SensitiveChangeDialog.Row("Longitud", currentLongitude, newLongitude)
        );
        com.example.hotelgo.util.SensitiveChangeDialog.show(context, "Confirmar cambio de ubicación", rows, () -> {
            AdminHotelRepository.setLocation(context, address, lat, lng);
            Toast.makeText(context, "Ubicación guardada", Toast.LENGTH_SHORT).show();
        });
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