package com.example.hotelgo.admin.fragments;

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
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.model.HotelService;
import com.example.hotelgo.model.ServiceIcon;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.Locale;

/** Alta o edición de un servicio: nombre, descripción, precio e ícono. */
public class AdminServiceFormFragment extends Fragment {

    public static final String ARG_SERVICE_ID = "serviceId";

    private static final int NAME_MIN = 3;
    private static final int NAME_MAX = 40;
    private static final int DESC_MIN = 10;
    private static final int DESC_MAX = 200;
    private static final double MAX_PRICE = 10000;

    /** Nombre de 3 a 40 caracteres con letras y sin repetir otro servicio del hotel. */
    @Nullable
    private static String validarNombre(String name, @Nullable HotelService editing) {
        if (name.isEmpty()) return "Ingresa el nombre del servicio";
        if (name.length() < NAME_MIN) return "Mínimo " + NAME_MIN + " caracteres";
        if (name.length() > NAME_MAX) return "Máximo " + NAME_MAX + " caracteres";
        if (!name.matches(".*\\p{L}.*")) return "El nombre debe tener letras";
        for (HotelService otro : AdminHotelRepository.getServices()) {
            boolean mismo = editing != null && otro.getId() == editing.getId();
            if (!mismo && otro.getName() != null && otro.getName().trim().equalsIgnoreCase(name)) {
                return "Ya tienes un servicio con ese nombre";
            }
        }
        return null;
    }

    /** Solo puede existir un traslado de cada tipo por hotel, incluso si está deshabilitado. */
    @Nullable
    private static String validarTipo(@Nullable String tipo, @Nullable HotelService editing) {
        if (tipo == null) return null;
        for (HotelService otro : AdminHotelRepository.getServices()) {
            if (editing != null && otro.getId() == editing.getId()) continue;
            if (tipo.equals(otro.getTipo())) {
                return HotelService.TIPO_LLEGADA.equals(tipo)
                        ? "Ya tienes un servicio con el ícono Traslado: edítalo en la lista"
                        : "Ya tienes un servicio con el ícono Aeropuerto: edítalo en la lista";
            }
        }
        return null;
    }

    /** Descripción de 10 a 200 caracteres. */
    @Nullable
    private static String validarDescripcion(String description) {
        if (description.isEmpty()) return "Describe el servicio";
        if (description.length() < DESC_MIN) return "Descríbelo con al menos " + DESC_MIN + " caracteres";
        if (description.length() > DESC_MAX) return "Máximo " + DESC_MAX + " caracteres (tienes " + description.length() + ")";
        return null;
    }

    /** Clave del ícono elegido; mientras el admin no toque la lista se sugiere según el nombre. */
    private String iconKey = ServiceIcon.DEFAULT_KEY;
    private boolean iconManual;
    private IconAdapter iconAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_service_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        int serviceId = getArguments() != null ? getArguments().getInt(ARG_SERVICE_ID, -1) : -1;
        HotelService editing = serviceId >= 0 ? AdminHotelRepository.findService(serviceId) : null;
        AdminUi.bindTopBar(view, editing == null ? "Nuevo servicio" : "Editar servicio",
                editing == null ? null : editing.getName());
        // La flecha de volver siempre visible en esta pantalla
        View btnBack = view.findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setVisibility(View.VISIBLE);
            btnBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        }

        EditText etName = view.findViewById(R.id.etServiceName);
        EditText etDescription = view.findViewById(R.id.etServiceDescription);
        EditText etPrice = view.findViewById(R.id.etServicePrice);
        SwitchMaterial switchPaid = view.findViewById(R.id.switchPaid);
        View layoutPrice = view.findViewById(R.id.layoutPrice);
        TextView tvPaidHint = view.findViewById(R.id.tvPaidHint);
        SwitchMaterial switchAvailable = view.findViewById(R.id.switchAvailable);
        TextView btnDelete = view.findViewById(R.id.btnDeleteService);

        switchPaid.setOnCheckedChangeListener((button, paid) -> {
            layoutPrice.setVisibility(paid ? View.VISIBLE : View.GONE);
            tvPaidHint.setText(paid ? "Se cobra aparte de la estadía" : "Incluido gratis para los huéspedes");
        });
        view.findViewById(R.id.rowPaid).setOnClickListener(v -> switchPaid.toggle());

        if (editing != null && savedInstanceState == null) {
            etName.setText(editing.getName());
            etDescription.setText(editing.getDescription());
            if (editing.isPaid()) etPrice.setText(String.format(Locale.US, "%.2f", editing.getPrice()));
            if (editing.getIconKey() != null && !editing.getIconKey().isEmpty()) {
                iconKey = editing.getIconKey();
                iconManual = true;
            } else {
                iconKey = ServiceIcon.suggestKey(editing.getName());
            }
        }
        switchPaid.setChecked(editing == null || editing.isPaid());
        layoutPrice.setVisibility(switchPaid.isChecked() ? View.VISIBLE : View.GONE);
        switchAvailable.setChecked(editing == null || editing.isAvailable());

        RecyclerView rvIcons = view.findViewById(R.id.rvServiceIcons);
        rvIcons.setLayoutManager(new GridLayoutManager(requireContext(), 4));
        iconAdapter = new IconAdapter();
        rvIcons.setAdapter(iconAdapter);
        // Mientras no elija uno a mano, el ícono se sugiere según lo que escribe en el nombre
        etName.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                if (iconManual) return;
                iconKey = ServiceIcon.suggestKey(s.toString());
                iconAdapter.notifyDataSetChanged();
            }
        });

        if (editing == null) {
            btnDelete.setVisibility(View.GONE);
        } else {
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(v -> new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Eliminar servicio")
                    .setMessage("¿Seguro que quieres eliminar \"" + editing.getName() + "\"?\n\n"
                            + "Las reservas que ya lo pidieron conservan el servicio y su cobro.")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Eliminar", (dialog, which) -> {
                        AdminHotelRepository.deleteService(editing);
                        com.example.hotelgo.firestore.LogFirestore.evento(
                                com.example.hotelgo.firestore.CuentaFirestore.ROL_ADMIN,
                                "Eliminó el servicio " + editing.getName(), "Servicio eliminado.", "Servicios");
                        Toast.makeText(requireContext(), "Servicio eliminado", Toast.LENGTH_SHORT).show();
                        Navigation.findNavController(v).navigateUp();
                    })
                    .show());
        }

        view.findViewById(R.id.btnSaveService).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String description = etDescription.getText().toString().trim();
            boolean paid = switchPaid.isChecked();
            double price = 0;

            name = name.replaceAll("\\s+", " ");
            description = description.replaceAll("[ \t]+", " ");
            if (AdminHotelRepository.getHotelId() == 0) {
                Toast.makeText(requireContext(), "Tu hotel aún no se ha cargado. Inténtalo en unos segundos.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            String problema = validarNombre(name, editing);
            if (problema != null) {
                etName.setError(problema);
                return;
            }
            problema = validarDescripcion(description);
            if (problema != null) {
                etDescription.setError(problema);
                return;
            }
            problema = validarTipo(HotelService.tipoDe(iconKey, name), editing);
            if (problema != null) {
                Toast.makeText(requireContext(), problema, Toast.LENGTH_LONG).show();
                return;
            }
            if (paid) {
                String texto = etPrice.getText().toString().trim().replace(',', '.');
                try {
                    price = Double.parseDouble(texto);
                } catch (NumberFormatException e) {
                    price = 0;
                }
                if (price <= 0) {
                    etPrice.setError("Ingresa un precio mayor a 0");
                    return;
                }
                if (price > MAX_PRICE) {
                    etPrice.setError("El precio máximo es S/ " + (int) MAX_PRICE);
                    return;
                }
                if (texto.contains(".") && texto.length() - texto.indexOf('.') - 1 > 2) {
                    etPrice.setError("Máximo 2 decimales");
                    return;
                }
            }

            HotelService service = editing != null ? editing : AdminHotelRepository.addService(name, description, price, paid);
            service.setName(name);
            service.setDescription(description);
            service.setPaid(paid);
            service.setPrice(price);
            service.setAvailable(switchAvailable.isChecked());
            service.setIconKey(iconKey);

            // Firestore: así los clientes ven el servicio en el detalle del hotel y al reservar
            AdminHotelRepository.saveService(service);
            com.example.hotelgo.firestore.LogFirestore.evento(com.example.hotelgo.firestore.CuentaFirestore.ROL_ADMIN,
                    (editing == null ? "Creó" : "Editó") + " el servicio " + service.getName(),
                    service.isPaid() ? "Servicio con costo de S/ " + String.format(Locale.US, "%.2f", service.getPrice())
                            : "Servicio gratuito.", "Servicios");

            Toast.makeText(requireContext(), editing == null ? "Servicio creado" : "Servicio actualizado",
                    Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigateUp();
        });
    }

    /** Cuadrícula de íconos: toca uno para elegirlo (queda resaltado). */
    private class IconAdapter extends RecyclerView.Adapter<IconAdapter.Holder> {

        class Holder extends RecyclerView.ViewHolder {
            final android.widget.ImageView icon;
            final TextView label;
            final View circle;

            Holder(@NonNull View itemView, View circle, android.widget.ImageView icon, TextView label) {
                super(itemView);
                this.circle = circle;
                this.icon = icon;
                this.label = label;
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            android.content.Context c = parent.getContext();
            float d = c.getResources().getDisplayMetrics().density;
            android.widget.LinearLayout item = new android.widget.LinearLayout(c);
            item.setOrientation(android.widget.LinearLayout.VERTICAL);
            item.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            item.setPadding(0, (int) (6 * d), 0, (int) (6 * d));
            android.widget.FrameLayout circle = new android.widget.FrameLayout(c);
            circle.setLayoutParams(new android.widget.LinearLayout.LayoutParams((int) (56 * d), (int) (56 * d)));
            android.widget.ImageView icon = new android.widget.ImageView(c);
            android.widget.FrameLayout.LayoutParams lp =
                    new android.widget.FrameLayout.LayoutParams((int) (26 * d), (int) (26 * d));
            lp.gravity = android.view.Gravity.CENTER;
            icon.setLayoutParams(lp);
            circle.addView(icon);
            TextView label = new TextView(c);
            label.setTextSize(11);
            label.setGravity(android.view.Gravity.CENTER);
            label.setPadding(0, (int) (4 * d), 0, 0);
            item.addView(circle);
            item.addView(label);
            return new Holder(item, circle, icon, label);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            ServiceIcon.Option option = ServiceIcon.OPTIONS[position];
            boolean selected = option.key.equals(iconKey);
            android.content.Context c = holder.itemView.getContext();
            holder.icon.setImageResource(option.drawable);
            holder.icon.setColorFilter(androidx.core.content.ContextCompat.getColor(c,
                    selected ? R.color.hg_ink : R.color.hg_gold_dark));
            holder.circle.setBackgroundResource(selected ? R.drawable.bg_chip_active : R.drawable.bg_avatar);
            holder.label.setText(option.label);
            holder.label.setTextColor(androidx.core.content.ContextCompat.getColor(c,
                    selected ? R.color.hg_ink : R.color.hg_gray));
            holder.itemView.setOnClickListener(v -> {
                iconKey = option.key;
                iconManual = true;
                notifyDataSetChanged();
            });
        }

        @Override
        public int getItemCount() {
            return ServiceIcon.OPTIONS.length;
        }
    }
}
