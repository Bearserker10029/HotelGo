package com.example.hotelgo.superadmin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.User;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * Selector de administrador (bottom sheet con buscador en tiempo real). Lo usan "Nuevo Hotel" y "Editar hotel"
 * para que ambas pantallas se vean y se comporten igual.
 */
public final class AdminPicker {

    public interface OnAdminElegido {
        void onElegido(User admin);
    }

    private AdminPicker() {
    }

    /** @param admins administradores que se pueden elegir (el que llama decide: libres, o libres + el actual) */
    public static void mostrar(Fragment fragment, List<User> admins, OnAdminElegido onElegido) {
        if (admins.isEmpty()) {
            new AlertDialog.Builder(fragment.requireContext())
                    .setTitle("Sin administradores libres")
                    .setMessage("Todos los administradores registrados ya tienen un hotel asignado. "
                            + "Puedes crear uno nuevo en Usuarios.")
                    .setPositiveButton("Aceptar", null)
                    .show();
            return;
        }

        BottomSheetDialog bottomSheet = new BottomSheetDialog(fragment.requireContext());
        View sheetView = fragment.getLayoutInflater().inflate(R.layout.bottom_sheet_select_admin, null);
        bottomSheet.setContentView(sheetView);

        RecyclerView rvAdmins = sheetView.findViewById(R.id.rvAdmins);
        EditText etSearchAdmin = sheetView.findViewById(R.id.etSearchAdmin);
        TextView tvEmptyAdmins = sheetView.findViewById(R.id.tvEmptyAdmins);
        rvAdmins.setLayoutManager(new LinearLayoutManager(fragment.requireContext()));

        List<User> listaFiltrada = new ArrayList<>(admins);
        AdminSelectAdapter adapter = new AdminSelectAdapter(listaFiltrada, admin -> {
            onElegido.onElegido(admin);
            bottomSheet.dismiss();
        });
        rvAdmins.setAdapter(adapter);

        ChipFilter.bindSearch(etSearchAdmin, () -> {
            String query = ChipFilter.normalize(etSearchAdmin.getText().toString().trim());
            listaFiltrada.clear();
            for (User u : admins) {
                if (ChipFilter.matches(query, u.getNombre(), u.getEmail())) listaFiltrada.add(u);
            }
            adapter.notifyDataSetChanged();
            ChipFilter.showEmpty(rvAdmins, tvEmptyAdmins, listaFiltrada.size(), "No hay administradores que coincidan");
        });

        com.example.hotelgo.util.SheetTeclado.ajustar(bottomSheet, sheetView, rvAdmins);
        bottomSheet.show();
    }

    private static class AdminSelectAdapter extends RecyclerView.Adapter<AdminSelectAdapter.ViewHolder> {
        private final List<User> items;
        private final OnAdminElegido listener;

        AdminSelectAdapter(List<User> items, OnAdminElegido listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_select, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            User user = items.get(position);
            holder.tvName.setText(user.getNombre());
            holder.tvEmail.setText(user.getEmail());
            holder.itemView.setOnClickListener(v -> listener.onElegido(user));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final TextView tvName;
            final TextView tvEmail;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvAdminItemName);
                tvEmail = itemView.findViewById(R.id.tvAdminItemEmail);
            }
        }
    }
}
