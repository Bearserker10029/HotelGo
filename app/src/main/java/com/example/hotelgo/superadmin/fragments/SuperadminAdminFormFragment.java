package com.example.hotelgo.superadmin.fragments;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.auth.AdminProvisioner;
import com.example.hotelgo.auth.PasswordPolicy;
import com.example.hotelgo.data.SuperadminHotelRepository;
import com.example.hotelgo.data.UserRepository;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.model.SuperadminLog;
import com.example.hotelgo.model.User;
import com.example.hotelgo.superadmin.ChipFilter;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * Formulario del CRUD de administradores de hotel: sin argumentos crea uno nuevo; con ARG_USER_ID edita ese
 * administrador. Guarda en el repositorio (JSON interno) y en Firestore (colección "usuarios").
 */
public class SuperadminAdminFormFragment extends Fragment {

    public static final String ARG_USER_ID = "userId";
    private static final String STATE_HOTEL_ID = "hotelId";

    private User editando;          // null = crear
    private SuperadminHotel hotelSeleccionado;

    private EditText etName;
    private EditText etEmail;
    private TextView tvSelectedHotel;
    private SwitchCompat switchStatus;
    private TextView tvStatus;
    private EditText etPassword;

    /** Argumentos para editar un administrador existente. */
    public static Bundle argsEditar(int userId) {
        Bundle args = new Bundle();
        args.putInt(ARG_USER_ID, userId);
        return args;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_admin_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etName = view.findViewById(R.id.etAdminName);
        etEmail = view.findViewById(R.id.etAdminEmail);
        tvSelectedHotel = view.findViewById(R.id.tvSelectedHotel);
        switchStatus = view.findViewById(R.id.switchAdminStatus);
        tvStatus = view.findViewById(R.id.tvAdminStatus);
        TextView btnSave = view.findViewById(R.id.btnSaveAdmin);
        etPassword = view.findViewById(R.id.etAdminPassword);

        int userId = getArguments() != null ? getArguments().getInt(ARG_USER_ID, -1) : -1;
        editando = userId > 0 ? UserRepository.findByIdOrNull(userId) : null;

        if (editando != null) {
            ((TextView) view.findViewById(R.id.tvFormTitle)).setText("Editar administrador");
            btnSave.setText("Guardar cambios");
            // Los EditText restauran su texto solos al rotar; solo se precargan la primera vez
            if (savedInstanceState == null) {
                etName.setText(editando.getNombre());
                etEmail.setText(editando.getEmail());
                switchStatus.setChecked(editando.isActivo());
                hotelSeleccionado = resolverHotel(editando);
            }
        }
        if (savedInstanceState != null) {
            int hotelId = savedInstanceState.getInt(STATE_HOTEL_ID, 0);
            hotelSeleccionado = hotelId > 0 ? SuperadminHotelRepository.findById(hotelId) : null;
        }

        // Contraseña temporal: solo al crear. Ya viene generada; el superadmin puede cambiarla o generar otra
        View layoutPassword = view.findViewById(R.id.layoutPassword);
        layoutPassword.setVisibility(editando == null ? View.VISIBLE : View.GONE);
        if (editando == null) {
            if (savedInstanceState == null) etPassword.setText(AdminProvisioner.claveTemporal());
            view.findViewById(R.id.btnGeneratePassword).setOnClickListener(v ->
                    etPassword.setText(AdminProvisioner.claveTemporal()));
        }

        mostrarHotel();
        mostrarEstado(switchStatus.isChecked());
        switchStatus.setOnCheckedChangeListener((b, checked) -> mostrarEstado(checked));

        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.btnSelectHotel).setOnClickListener(v -> elegirHotel());
        btnSave.setOnClickListener(v -> guardar());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_HOTEL_ID, hotelSeleccionado != null ? hotelSeleccionado.getId() : 0);
    }

    /** El admin por id (fuente de verdad); si el documento es anterior a esa migración, resuelve por nombre. */
    private static SuperadminHotel resolverHotel(User admin) {
        if (admin.getHotelAsignadoId() > 0) return SuperadminHotelRepository.findById(admin.getHotelAsignadoId());
        return admin.getHotelAsignado() != null ? SuperadminHotelRepository.findByName(admin.getHotelAsignado()) : null;
    }

    /**
     * Mismo selector que "Administrador del hotel" en Nuevo Hotel: bottom sheet con buscador en tiempo real.
     * Solo muestra hoteles sin administrador (y el que ya tiene, si se está editando).
     */
    private void elegirHotel() {
        List<SuperadminHotel> libres = UserRepository.hotelesLibres(editando);

        BottomSheetDialog bottomSheet = new BottomSheetDialog(requireContext());
        View sheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_select_hotel, null);
        bottomSheet.setContentView(sheetView);

        RecyclerView rvHotels = sheetView.findViewById(R.id.rvHotels);
        EditText etSearchHotel = sheetView.findViewById(R.id.etSearchHotel);
        TextView tvEmptyHotels = sheetView.findViewById(R.id.tvEmptyHotels);
        View btnClearHotel = sheetView.findViewById(R.id.btnClearHotel);
        rvHotels.setLayoutManager(new LinearLayoutManager(requireContext()));

        List<SuperadminHotel> listaFiltrada = new ArrayList<>(libres);
        HotelSelectAdapter adapter = new HotelSelectAdapter(listaFiltrada, hotel -> {
            hotelSeleccionado = hotel;
            mostrarHotel();
            bottomSheet.dismiss();
        });
        rvHotels.setAdapter(adapter);
        ChipFilter.showEmpty(rvHotels, tvEmptyHotels, listaFiltrada.size(), "Todos los hoteles tienen administrador");

        ChipFilter.bindSearch(etSearchHotel, () -> {
            String query = ChipFilter.normalize(etSearchHotel.getText().toString().trim());
            listaFiltrada.clear();
            for (SuperadminHotel h : libres) {
                if (ChipFilter.matches(query, h.getNombre(), h.getCiudad())) listaFiltrada.add(h);
            }
            adapter.notifyDataSetChanged();
            ChipFilter.showEmpty(rvHotels, tvEmptyHotels, listaFiltrada.size(), "No hay hoteles que coincidan");
        });

        // El hotel es opcional: si ya hay uno elegido, se puede quitar
        btnClearHotel.setVisibility(hotelSeleccionado != null ? View.VISIBLE : View.GONE);
        btnClearHotel.setOnClickListener(v -> {
            hotelSeleccionado = null;
            mostrarHotel();
            bottomSheet.dismiss();
        });

        com.example.hotelgo.util.SheetTeclado.ajustar(bottomSheet, sheetView, rvHotels);
        bottomSheet.show();
    }

    private void mostrarHotel() {
        boolean tiene = hotelSeleccionado != null;
        tvSelectedHotel.setText(tiene ? hotelSeleccionado.getNombre() : "Seleccionar hotel");
        tvSelectedHotel.setTextColor(ContextCompat.getColor(requireContext(), tiene ? R.color.hg_ink : R.color.hg_gray));
    }

    private void mostrarEstado(boolean activo) {
        tvStatus.setText(activo ? "Activo" : "Suspendido");
        tvStatus.setTextColor(ContextCompat.getColor(requireContext(), activo ? R.color.hg_green : R.color.hg_red));
    }

    private void guardar() {
        String nombre = etName.getText().toString().trim().replaceAll("\\s+", " ");
        String email = etEmail.getText().toString().trim().toLowerCase();
        boolean activo = switchStatus.isChecked();

        boolean ok = true;
        if (nombre.split(" ").length < 2) {
            etName.setError("Ingresa nombre y apellido");
            ok = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Correo electrónico inválido");
            ok = false;
        } else if (UserRepository.emailExists(email, editando != null ? editando.getId() : -1)) {
            etEmail.setError("Ya existe un usuario con ese correo");
            ok = false;
        }
        if (editando == null) {
            String problema = PasswordPolicy.validar(etPassword.getText().toString().trim(), email);
            if (problema != null) {
                etPassword.setError(problema);
                ok = false;
            }
        }
        if (!ok) return;

        if (editando == null) {
            crearConClaveTemporal(nombre, email, activo);
            return; // sigue en pantalla hasta que el superadmin vea la clave temporal
        } else {
            UserRepository.updateAdmin(requireContext(), editando, nombre, email, hotelSeleccionado, activo);
            LogFirestore.agregar("Editó al administrador " + nombre, SuperadminLog.TYPE_SYSTEM,
                    "Datos actualizados: " + nombre + " (" + email + "), "
                            + (hotelSeleccionado != null ? "hotel " + hotelSeleccionado.getNombre() : "sin hotel") + ", "
                            + (activo ? "activo" : "suspendido") + ".", "Gestión de usuarios");
            Toast.makeText(requireContext(), "Cambios guardados", Toast.LENGTH_SHORT).show();
        }
        Navigation.findNavController(requireView()).navigateUp();
    }

    /**
     * Crea la cuenta de Firebase con una contraseña temporal, guarda al administrador y muestra la clave para
     * enviársela por correo con el aviso de cambiarla a la brevedad.
     */
    private void crearConClaveTemporal(String nombre, String email, boolean activo) {
        final String clave = etPassword.getText().toString().trim();
        final SuperadminHotel hotel = hotelSeleccionado;
        final View btnSave = requireView().findViewById(R.id.btnSaveAdmin);
        final Context contexto = requireContext().getApplicationContext();
        btnSave.setEnabled(false);
        Toast.makeText(requireContext(), "Creando la cuenta…", Toast.LENGTH_SHORT).show();

        AdminProvisioner.crearCuenta(requireContext(), email, clave, new AdminProvisioner.Resultado() {
            @Override
            public void creada() {
                guardarNuevo(contexto, nombre, email, activo, hotel, clave, true);
            }

            @Override
            public void yaExistia() {
                // Ya tiene cuenta (p. ej. entró antes con Google): no se le asigna clave temporal
                guardarNuevo(contexto, nombre, email, activo, hotel, null, false);
            }

            @Override
            public void error(Exception e) {
                if (!isAdded()) return;
                btnSave.setEnabled(true);
                new AlertDialog.Builder(requireContext())
                        .setTitle("No se pudo crear la cuenta")
                        .setMessage("Firebase no pudo crear la cuenta del administrador. Revisa tu conexión "
                                + "e inténtalo de nuevo.")
                        .setPositiveButton("Entendido", null)
                        .show();
            }
        });
    }

    private void guardarNuevo(Context contexto, String nombre, String email, boolean activo, SuperadminHotel hotel,
                              String clave, boolean conClave) {
        // La pantalla pudo cerrarse mientras Firebase respondía: el administrador se guarda igual
        User nuevo = UserRepository.createAdmin(contexto, nombre, email, hotel, activo, conClave);
        String nombreHotel = hotel != null ? hotel.getNombre() : null;
        LogFirestore.agregar("Creó al administrador " + nuevo.getNombre(), SuperadminLog.TYPE_SYSTEM,
                "Nuevo administrador " + nuevo.getNombre() + " (" + nuevo.getEmail() + ")"
                        + (nombreHotel != null ? " asignado al hotel " + nombreHotel : " sin hotel asignado")
                        + (conClave ? ", con contraseña temporal." : ", con una cuenta que ya existía."),
                "Gestión de usuarios");
        if (!isAdded()) return;

        View raiz = requireView();
        AlertDialog.Builder dialogo = new AlertDialog.Builder(requireContext()).setCancelable(false);
        if (conClave) {
            dialogo.setTitle("Administrador creado")
                    .setMessage("Cuenta: " + email + "\nContraseña temporal: " + clave
                            + "\n\nEnvíale estos datos por correo. El mensaje le indica que cambie la contraseña "
                            + "a la brevedad; la app también se lo pedirá al ingresar.\n\n"
                            + "Esta clave no se vuelve a mostrar.")
                    .setPositiveButton("Enviar por correo", (d, w) -> {
                        try {
                            startActivity(Intent.createChooser(
                                    AdminProvisioner.intentCorreo(nombre, email, clave, nombreHotel), "Enviar con"));
                        } catch (ActivityNotFoundException e) {
                            Toast.makeText(contexto, "No hay una app de correo instalada", Toast.LENGTH_LONG).show();
                        }
                        Navigation.findNavController(raiz).navigateUp();
                    })
                    .setNeutralButton("Copiar clave", (d, w) -> {
                        ClipboardManager cm = (ClipboardManager) contexto.getSystemService(Context.CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(ClipData.newPlainText("Contraseña temporal", clave));
                        Toast.makeText(contexto, "Clave copiada", Toast.LENGTH_SHORT).show();
                        Navigation.findNavController(raiz).navigateUp();
                    })
                    .setNegativeButton("Cerrar", (d, w) -> Navigation.findNavController(raiz).navigateUp());
        } else {
            dialogo.setTitle("Administrador creado")
                    .setMessage(email + " ya tenía una cuenta en HotelGo, así que entra con su contraseña "
                            + "actual (o con Google). No se asignó contraseña temporal.")
                    .setPositiveButton("Entendido", (d, w) -> Navigation.findNavController(raiz).navigateUp());
        }
        dialogo.show();
    }

    /** Fila del bottom sheet: ícono, nombre y ciudad del hotel (mismo estilo que el selector de admins). */
    private static class HotelSelectAdapter extends RecyclerView.Adapter<HotelSelectAdapter.ViewHolder> {

        interface OnHotelClick {
            void onClick(SuperadminHotel hotel);
        }

        private final List<SuperadminHotel> items;
        private final OnHotelClick listener;

        HotelSelectAdapter(List<SuperadminHotel> items, OnHotelClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hotel_select, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            SuperadminHotel hotel = items.get(position);
            holder.tvName.setText(hotel.getNombre());
            holder.tvCity.setText(hotel.getCiudad() + " • " + hotel.getEstado());
            holder.itemView.setOnClickListener(v -> listener.onClick(hotel));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final TextView tvName;
            final TextView tvCity;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvHotelItemName);
                tvCity = itemView.findViewById(R.id.tvHotelItemCity);
            }
        }
    }
}
