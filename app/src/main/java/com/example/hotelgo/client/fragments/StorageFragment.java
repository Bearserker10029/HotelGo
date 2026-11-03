package com.example.hotelgo.client.fragments;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.hotelgo.client.ClientActivity;
import com.example.hotelgo.client.ClientNotifications;
import com.example.hotelgo.databinding.ClientStorageBinding;
import com.example.hotelgo.model.TextoGuardado;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.Date;

/**
 * Lab 5 (Cliente): almacenamiento interno en JSON con Gson, almacenamiento compartido con el
 * Storage Access Framework y SharedPreferences para el último texto y el contador de aperturas.
 */
public class StorageFragment extends Fragment {

    private static final String TAG = "StorageFragment";
    private static final String ARCHIVO_INTERNO = "texto_app.json";
    private static final String ARCHIVO_COMPARTIDO = "archivo.txt";
    private static final String STATE_TEXTO_PENDIENTE = "texto_pendiente";

    private final Gson gson = new Gson();

    private ClientStorageBinding binding;
    private SharedPreferences prefs;

    /** Texto capturado al pulsar GUARDAR COMPARTIDO; se escribe cuando el usuario elige el destino. */
    private String textoPendiente;

    private final ActivityResultLauncher<Intent> crearDocumento = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null
                        || result.getData().getData() == null) {
                    return; // el usuario canceló el selector
                }
                escribirDocumento(result.getData().getData());
            });

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            textoPendiente = savedInstanceState.getString(STATE_TEXTO_PENDIENTE);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = ClientStorageBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = requireContext().getSharedPreferences(ClientActivity.PREFS_NAME, Context.MODE_PRIVATE);

        restaurarPreferencias();

        binding.btnBack.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        // Como pestaña del perfil el título lo da la pestaña y "Atrás" lo maneja el host
        if (getParentFragment() instanceof ProfileHostFragment) {
            binding.clientTopBar.setVisibility(View.GONE);
        }
        binding.etTexto.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                prefs.edit().putString(ClientActivity.KEY_ULTIMO_TEXTO, s.toString()).apply();
            }
        });

        binding.btnGuardarInterno.setOnClickListener(v -> guardarInterno());
        binding.btnGuardarCompartido.setOnClickListener(v -> guardarCompartido());
        binding.btnListar.setOnClickListener(v -> listar());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_TEXTO_PENDIENTE, textoPendiente);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /** Restaura el último texto y el contador de aperturas (valores por defecto si no existen). */
    private void restaurarPreferencias() {
        String ultimoTexto = prefs.getString(ClientActivity.KEY_ULTIMO_TEXTO, "");
        int aperturas = prefs.getInt(ClientActivity.KEY_APERTURAS, 0);
        binding.etTexto.setText(ultimoTexto);
        binding.tvAperturas.setText("Aperturas de la app: " + aperturas);
    }

    /** Devuelve el texto escrito o null (avisando al usuario) si está vacío. */
    private String textoEscrito() {
        String texto = binding.etTexto.getText().toString().trim();
        if (texto.isEmpty()) {
            Toast.makeText(requireContext(), "Escribe un texto primero", Toast.LENGTH_SHORT).show();
            return null;
        }
        return texto;
    }

    private void guardarInterno() {
        String texto = textoEscrito();
        if (texto == null) return;

        String json = gson.toJson(new TextoGuardado(texto, System.currentTimeMillis()));
        try (FileOutputStream fos = requireContext().openFileOutput(ARCHIVO_INTERNO, Context.MODE_PRIVATE);
             OutputStreamWriter writer = new OutputStreamWriter(fos)) {
            writer.write(json);
            Toast.makeText(requireContext(), "Guardado en " + ARCHIVO_INTERNO, Toast.LENGTH_SHORT).show();
            Log.d(TAG, "Guardado interno: " + json);
        } catch (IOException e) {
            Log.e(TAG, "Error al guardar " + ARCHIVO_INTERNO, e);
            Toast.makeText(requireContext(), "No se pudo guardar el archivo", Toast.LENGTH_SHORT).show();
        }
    }

    private void guardarCompartido() {
        String texto = textoEscrito();
        if (texto == null) return;
        textoPendiente = texto;

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, ARCHIVO_COMPARTIDO);
        crearDocumento.launch(intent);
    }

    /** Escribe el texto en el documento elegido; solo si termina bien muestra la notificación. */
    private void escribirDocumento(Uri uri) {
        String texto = textoPendiente;
        if (texto == null || !isAdded()) return; // el resultado puede llegar con el fragment ya desacoplado

        try (ParcelFileDescriptor pfd = requireContext().getContentResolver().openFileDescriptor(uri, "w");
             FileWriter writer = new FileWriter(pfd.getFileDescriptor())) {
            writer.write(texto);
        } catch (IOException | NullPointerException e) {
            Log.e(TAG, "Error al escribir el documento compartido", e);
            Toast.makeText(requireContext(), "No se pudo guardar el archivo", Toast.LENGTH_SHORT).show();
            return;
        }

        textoPendiente = null;
        Toast.makeText(requireContext(), "Archivo guardado", Toast.LENGTH_SHORT).show();
        ClientNotifications.notifyFileSaved(requireContext(), texto);
    }

    private void listar() {
        StringBuilder sb = new StringBuilder("Archivos internos:\n");
        String[] archivos = requireContext().fileList();
        if (archivos.length == 0) {
            sb.append("(ninguno)\n");
        }
        for (String archivo : archivos) {
            sb.append("• ").append(archivo).append('\n');
        }

        sb.append("\nContenido de ").append(ARCHIVO_INTERNO).append(":\n");
        sb.append(leerInterno());

        String resultado = sb.toString();
        binding.tvResultado.setText(resultado);
        Log.d(TAG, resultado);
    }

    private String leerInterno() {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(requireContext().openFileInput(ARCHIVO_INTERNO)))) {
            StringBuilder json = new StringBuilder();
            String linea;
            while ((linea = reader.readLine()) != null) {
                json.append(linea);
            }
            TextoGuardado guardado = gson.fromJson(json.toString(), TextoGuardado.class);
            if (guardado == null) return "(archivo vacío)";
            return guardado.getTexto() + "\n(guardado: " + new Date(guardado.getGuardadoEn()) + ")";
        } catch (FileNotFoundException e) {
            return "(aún no existe, usa GUARDAR INTERNO)";
        } catch (IOException | JsonSyntaxException e) {
            Log.e(TAG, "Error al leer " + ARCHIVO_INTERNO, e);
            return "(no se pudo leer el archivo)";
        }
    }
}
