package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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

import com.example.hotelgo.R;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.model.Hotel;

/** Pantalla propia para escribir la descripción que los clientes ven en el detalle del hotel. */
public class AdminDescriptionFragment extends Fragment {

    public static final int MIN = 20;
    public static final int MAX = 500;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_description, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AdminUi.bindTopBar(view, "Descripción del hotel", null);
        View back = view.findViewById(R.id.btnBack);
        back.setVisibility(View.VISIBLE); // siempre hay a dónde volver
        back.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        Hotel hotel = AdminHotelRepository.getHotel();
        if (hotel == null) {
            Toast.makeText(requireContext(), "Aún no tienes un hotel asignado", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        ((TextView) view.findViewById(R.id.tvDescHotel)).setText(hotel.getName());

        EditText campo = view.findViewById(R.id.etHotelDescription);
        TextView contador = view.findViewById(R.id.tvDescCounter);
        TextView error = view.findViewById(R.id.tvDescError);
        EditText campoTelefono = view.findViewById(R.id.etHotelPhone);
        TextView errorTelefono = view.findViewById(R.id.tvPhoneError);
        if (savedInstanceState == null) {
            campo.setText(hotel.getDescription());
            campoTelefono.setText(hotel.getPhone());
        }
        campoTelefono.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { errorTelefono.setVisibility(View.GONE); }
        });
        campo.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                pintarContador(contador, s.toString().trim().length());
                error.setVisibility(View.GONE);
            }
        });
        pintarContador(contador, campo.getText().toString().trim().length());

        view.findViewById(R.id.btnSaveDescription).setOnClickListener(v -> {
            String texto = campo.getText().toString().trim().replaceAll("[ \\t]+", " ");
            String problema = validar(texto);
            if (problema != null) {
                error.setText(problema);
                error.setVisibility(View.VISIBLE);
                return;
            }
            String telefono = campoTelefono.getText().toString().trim();
            String problemaTelefono = validarTelefono(telefono);
            if (problemaTelefono != null) {
                errorTelefono.setText(problemaTelefono);
                errorTelefono.setVisibility(View.VISIBLE);
                return;
            }
            HotelRepository.saveInfo(hotel, texto, normalizarTelefono(telefono));
            LogFirestore.evento(CuentaFirestore.ROL_ADMIN, "Actualizó la descripción y el teléfono del hotel",
                    "Nueva descripción de " + hotel.getName() + " (" + texto.length() + " caracteres)"
                            + (telefono.isEmpty() ? "." : " y teléfono " + normalizarTelefono(telefono) + "."), "Mi hotel");
            Toast.makeText(requireContext(), "Información guardada", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigateUp();
        });
    }

    /** Teléfono guardado: sin espacios ni prefijo +51 ("+51 984 123 456" → "984123456"). */
    public static String normalizarTelefono(String texto) {
        return com.example.hotelgo.util.PeruPhone.normalizar(texto);
    }

    /** Opcional. Si se escribe debe ser un teléfono peruano real (ver PeruPhone). null si es válido. */
    @Nullable
    public static String validarTelefono(String texto) {
        return com.example.hotelgo.util.PeruPhone.validar(texto);
    }

    private static void pintarContador(TextView contador, int largo) {
        contador.setText(largo + " / " + MAX + " (mínimo " + MIN + ")");
        contador.setTextColor(contador.getContext().getColor(
                largo > MAX ? R.color.hg_red : R.color.hg_gray));
    }

    /** Obligatoria, de 20 a 500 caracteres y con letras (no solo números o signos). null si es válida. */
    @Nullable
    public static String validar(String texto) {
        if (texto == null || texto.isEmpty()) return "Escribe la descripción del hotel";
        if (texto.length() < MIN) {
            return "Muy corta: escribe al menos " + MIN + " caracteres (tienes " + texto.length() + ")";
        }
        if (texto.length() > MAX) {
            return "Muy larga: máximo " + MAX + " caracteres (tienes " + texto.length() + ")";
        }
        if (!texto.matches(".*\\p{L}.*")) return "La descripción debe tener texto, no solo números o signos";
        return null;
    }
}
