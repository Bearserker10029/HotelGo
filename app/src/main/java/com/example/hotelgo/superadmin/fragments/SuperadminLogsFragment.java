package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.SuperadminLogAdapter;
import com.example.hotelgo.data.SuperadminLogRepository;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.model.SuperadminLog;
import com.example.hotelgo.superadmin.ChipFilter;

import java.util.List;

public class SuperadminLogsFragment extends Fragment {

    // Categoría de cada chip, en el orden del layout: Todos, Login, Cambios, Errores
    private static final String[] CATEGORIAS = {
            null,
            SuperadminLogRepository.CATEGORY_LOGIN,
            SuperadminLogRepository.CATEGORY_CHANGES,
            SuperadminLogRepository.CATEGORY_ERRORS
    };

    // Rol de cada chip del segundo renglón: Admin hotel, Cliente, Taxista
    private static final String[] ROLES = {"admin", "cliente", "taxista"};

    private int chipSeleccionado = 0;
    private int rolSeleccionado = -1; // -1 = todos los roles (ningún chip activo)
    private RecyclerView rvLogs;
    private EditText etSearch;
    private SuperadminLogAdapter adapter;
    private android.content.SharedPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_logs, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvLogs = view.findViewById(R.id.rvLogs);
        rvLogs.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvLogs.setHasFixedSize(true);
        adapter = null;
        etSearch = view.findViewById(R.id.etSearch);

        ChipFilter.bindChips(view.findViewById(R.id.layoutFilterChips), chipSeleccionado, index -> {
            chipSeleccionado = index;
            mostrarLogs();
        });
        android.widget.LinearLayout rolRow = view.findViewById(R.id.layoutRoleChips);
        ChipFilter.bindChips(rolRow, rolSeleccionado, index -> {
            rolSeleccionado = index;
            mostrarLogs();
        });
        // Tocar de nuevo el chip activo lo apaga y vuelve a mostrar todos los roles
        for (int i = 0; i < rolRow.getChildCount(); i++) {
            final int idx = i;
            final View chip = rolRow.getChildAt(i);
            chip.setOnClickListener(v -> {
                rolSeleccionado = rolSeleccionado == idx ? -1 : idx;
                ChipFilter.bindChipsVisual(rolRow, rolSeleccionado);
                mostrarLogs();
            });
        }
        ChipFilter.bindSearch(etSearch, this::mostrarLogs);
        mostrarLogs();

        // Lab 6: se leen los logs de Firestore (get) y se vuelve a pintar la lista con ellos arriba
        LogFirestore.obtener(remotos -> {
            SuperadminLogRepository.setRemoteLogs(remotos);
            if (isAdded() && getView() != null) mostrarLogs();
        });
    }

    private void mostrarLogs() {
        List<SuperadminLog> logs =
                SuperadminLogRepository.filter(etSearch.getText().toString(), CATEGORIAS[chipSeleccionado], rolSeleccionado < 0 ? null : ROLES[rolSeleccionado]);
        if (adapter == null) {
            adapter = new SuperadminLogAdapter(logs, requireContext(), log ->
                    Navigation.findNavController(requireView()).navigate(R.id.action_logs_to_logDetails,
                            SuperadminLogDetailsFragment.args(log.getId())));
            rvLogs.setAdapter(adapter);
        } else {
            adapter.actualizar(logs);
        }
        ChipFilter.showEmpty(rvLogs, requireView().findViewById(R.id.tvEmpty), logs.size(),
                "No hay eventos con este filtro.");
    }
}
