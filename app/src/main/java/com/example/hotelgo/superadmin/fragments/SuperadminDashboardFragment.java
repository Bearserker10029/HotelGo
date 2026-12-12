package com.example.hotelgo.superadmin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.SuperadminLogAdapter;
import com.example.hotelgo.data.SuperadminHotelRepository;
import com.example.hotelgo.data.TaxistaAdminRepository;
import com.example.hotelgo.firestore.CuentaFirestore;
import com.example.hotelgo.firestore.LogFirestore;
import com.example.hotelgo.firestore.UsuarioFirestore;
import com.example.hotelgo.network.dto.TaxistaDto;
import com.example.hotelgo.firestore.CuentaDto;
import com.example.hotelgo.data.SuperadminLogRepository;
import com.example.hotelgo.data.SuperadminReservationRepository;
import com.example.hotelgo.data.UserRepository;
import com.example.hotelgo.model.SuperadminHotel;
import com.example.hotelgo.model.SuperadminLog;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

/** Página "Resumen" del host Sistema; el encabezado con el avatar vive en el host. */
public class SuperadminDashboardFragment extends Fragment {

    private final Runnable onData = this::renderTotals;
    private SuperadminLogAdapter logAdapter;

    /** Cifras reales de los repositorios: se actualizan cuando llegan reservas u hoteles de Firestore. */
    private void renderTotals() {
        View view = getView();
        if (view == null) return;
        int active = 0;
        for (SuperadminHotel h : SuperadminHotelRepository.getHotels()) {
            if ("Activo".equalsIgnoreCase(h.getEstado())) active++;
        }
        LocalDate today = LocalDate.now(ZoneId.of("America/Lima"));
        SuperadminReservationRepository.Totals day = SuperadminReservationRepository.totals(0, today.toString());
        SuperadminReservationRepository.Totals month =
                SuperadminReservationRepository.totals(0, today.toString().substring(0, 7));
        SuperadminReservationRepository.Totals year =
                SuperadminReservationRepository.totals(0, today.toString().substring(0, 4));
        text(view, R.id.tvDashHotels, String.valueOf(active));
        text(view, R.id.tvDashReservations, String.valueOf(month.count));
        text(view, R.id.tvDashUsers, String.valueOf(UserRepository.getUsers().size()));
        text(view, R.id.tvDashSales, String.format(Locale.US, "S/ %,.0f", month.sales));
        text(view, R.id.tvDashPeriods, line("Hoy", day) + "\n" + line("Este mes", month) + "\n"
                + line("Este año", year));
    }

    private static String line(String label, SuperadminReservationRepository.Totals t) {
        return String.format(Locale.US, "%s: %d %s • S/ %,.2f", label, t.count,
                t.count == 1 ? "reserva" : "reservas", t.sales);
    }

    private static void text(View root, int id, String value) {
        ((TextView) root.findViewById(id)).setText(value);
    }

    @Override
    public void onDestroyView() {
        SuperadminReservationRepository.removeListener(onData);
        SuperadminHotelRepository.removeListener(onData);
        super.onDestroyView();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.superadmin_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SuperadminReservationRepository.addListener(onData);
        SuperadminHotelRepository.addListener(onData);
        renderTotals();

        // Configuramos el RecyclerView de alertas (los 3 eventos más recientes)
        RecyclerView rvDashboardLogs = view.findViewById(R.id.rvDashboardLogs);
        rvDashboardLogs.setLayoutManager(new LinearLayoutManager(requireContext()));
        logAdapter = new SuperadminLogAdapter(recentLogs(), requireContext(), log ->
                Toast.makeText(requireContext(), "Evento: " + log.getAction(), Toast.LENGTH_SHORT).show());
        rvDashboardLogs.setAdapter(logAdapter);

        // Antes estos datos solo se descargaban al abrir las pestañas Logs y Usuarios, y el Resumen salía
        // vacío hasta volver de otra pantalla. Ahora el propio Resumen los pide y se repinta al llegar.
        LogFirestore.obtener(remotos -> {
            SuperadminLogRepository.setRemoteLogs(remotos);
            if (isAdded() && getView() != null) logAdapter.actualizar(recentLogs());
        });
        UsuarioFirestore.obtenerAdmins(admins -> {
            if (UserRepository.syncAdminsFromFirestore(admins)) renderTotals();
        });
        CuentaFirestore.listarPorRol(CuentaFirestore.ROL_CLIENTE, new CuentaFirestore.OnCuentas() {
            @Override public void onResultado(List<CuentaDto> cuentas) {
                UserRepository.syncClientes(cuentas);
                renderTotals();
            }
            @Override public void onError(Exception e) { /* el Resumen sigue con lo que ya tiene */ }
        });
        TaxistaAdminRepository.listar(new TaxistaAdminRepository.OnLista() {
            @Override public void onResultado(List<TaxistaDto> taxistas) {
                UserRepository.syncTaxistas(taxistas);
                renderTotals();
            }
            @Override public void onError(String mensaje) { /* idem: no bloquea el resto */ }
        });
    }

    private static List<SuperadminLog> recentLogs() {
        List<SuperadminLog> todos = SuperadminLogRepository.getLogs();
        return todos.size() > 3 ? new java.util.ArrayList<>(todos.subList(0, 3)) : todos;
    }
}