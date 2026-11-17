package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.SuperadminLogAdapter;
import com.example.hotelgo.data.SuperadminLogRepository;
import com.example.hotelgo.model.SuperadminLog;

import java.util.List;

/** Página "Resumen" del host Sistema; el encabezado con el avatar vive en el host. */
public class SuperadminDashboardFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        //Obtenemos todos los logs del repositorio
        List<SuperadminLog> todosLosLogs = SuperadminLogRepository.getLogs();

        //Extraemos solo los 3 primeros para el resumen del Dashboard
        List<SuperadminLog> logsRecientes = todosLosLogs.size() > 3 ?
                todosLosLogs.subList(0, 3) : todosLosLogs;

        //Configuramos el RecyclerView
        RecyclerView rvDashboardLogs = view.findViewById(R.id.rvDashboardLogs);
        rvDashboardLogs.setLayoutManager(new LinearLayoutManager(requireContext()));

        //Reutilizamos el Adapter exacto que usamos en la pestaña de Logs
        rvDashboardLogs.setAdapter(new SuperadminLogAdapter(logsRecientes, requireContext(), log ->
                Toast.makeText(requireContext(), "Evento: " + log.getAction(), Toast.LENGTH_SHORT).show()
        ));
    }
}