package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.CheckinAdapter;
import com.example.hotelgo.admin.viewmodel.AdminCheckinViewModel;
import com.example.hotelgo.model.CheckinGuest;

import java.util.List;

/**
 * Pestaña "Check-in" de Recepción: lista SOLO las llegadas del día.
 * Las salidas viven en AdminCheckoutListFragment (pestaña Check-out).
 * Mismo ViewModel del host (scope de activity) para compartir estado con las badges.
 */
public class CheckinFragment extends Fragment {

    private AdminCheckinViewModel viewModel;
    private CheckinAdapter arrivalsAdapter;
    private TextView tvArrivalsCount;

    /** Cámara del sistema: la foto del QR que muestra el huésped (igual que el taxista con el QR del taxi). */
    private final androidx.activity.result.ActivityResultLauncher<Void> qrCamera = registerForActivityResult(
            new androidx.activity.result.contract.ActivityResultContracts.TakePicturePreview(), this::onQrPhoto);

    private final Runnable bookingsChanged = () -> {
        if (viewModel != null) viewModel.cargarDatos();
    };

    public CheckinFragment() {
        // Required empty public constructor
    }

    @Override
    public void onStart() {
        super.onStart();
        // Las reservas llegan y cambian en tiempo real desde Firestore: la lista de llegadas se recalcula
        com.example.hotelgo.data.BookingRepository.addListener(bookingsChanged);
    }

    @Override
    public void onStop() {
        com.example.hotelgo.data.BookingRepository.removeListener(bookingsChanged);
        super.onStop();
    }

    private void onQrPhoto(@Nullable android.graphics.Bitmap bitmap) {
        if (bitmap == null || !isAdded()) return;
        String code = com.example.hotelgo.util.CheckinQr.parse(com.example.hotelgo.util.CheckinQr.decode(bitmap));
        if (code == null) {
            Toast.makeText(requireContext(), "No se detectó un QR de reserva. Acércate e inténtalo de nuevo, o ingresa el código a mano.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        processCode(code);
    }

    private void showTypeCodeDialog() {
        android.widget.EditText input = new android.widget.EditText(requireContext());
        input.setHint("Ej. HG-ABC123");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        input.setSingleLine(true);
        android.widget.FrameLayout box = new android.widget.FrameLayout(requireContext());
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = pad;
        lp.rightMargin = pad;
        input.setLayoutParams(lp);
        box.addView(input);
        new AlertDialog.Builder(requireContext())
                .setTitle("Código de la reserva")
                .setMessage("El huésped lo ve debajo de su QR.")
                .setView(box)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Validar", (d, w) -> {
                    String code = com.example.hotelgo.util.CheckinQr.parse(input.getText().toString());
                    if (code == null) {
                        Toast.makeText(requireContext(), "Ese no parece un código de reserva (HG-...)", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    processCode(code);
                })
                .show();
    }

    /** Valida la reserva del QR contra las de ESTE hotel y registra el check-in si corresponde. */
    private void processCode(String code) {
        com.example.hotelgo.model.Booking booking = com.example.hotelgo.data.BookingRepository.findByCode(code);
        if (booking == null) {
            Toast.makeText(requireContext(), "La reserva " + code + " no pertenece a este hotel", Toast.LENGTH_LONG).show();
            return;
        }
        if (!com.example.hotelgo.data.BookingRepository.CONFIRMED.equals(booking.getEstado())) {
            Toast.makeText(requireContext(), "La reserva " + code + " no está confirmada (estado: " + booking.getEstado() + ")",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (!com.example.hotelgo.data.CheckinRepository.staysToday(booking, java.time.LocalDate.now())) {
            Toast.makeText(requireContext(), "La reserva " + code + " es del " + booking.getFechaCheckin() + " al "
                    + booking.getFechaCheckout() + ": hoy no corresponde check-in", Toast.LENGTH_LONG).show();
            return;
        }
        if (booking.getCheckinEn() > 0) {
            Toast.makeText(requireContext(), "El check-in de " + booking.getHuesped() + " ya estaba registrado",
                    Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(requireContext())
                .setTitle("Registrar check-in")
                .setMessage(booking.getHuesped() + "\n" + booking.getHabitacion() + " • " + booking.getCodigo() + "\n"
                        + booking.getFechaCheckin() + " – " + booking.getFechaCheckout())
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Confirmar", (d, w) -> {
                    com.example.hotelgo.data.BookingRepository.registerCheckin(booking);
                    viewModel.cargarDatos();
                    Toast.makeText(requireContext(), "Check-in registrado: " + booking.getHuesped(), Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_chekin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // FIX: mismo ViewModel que el host y la pestaña Check-out (antes creaba uno propio)
        viewModel = new ViewModelProvider(requireActivity()).get(AdminCheckinViewModel.class);

        tvArrivalsCount = view.findViewById(R.id.tvArrivalsCount);
        view.findViewById(R.id.btnScanCheckinQr).setOnClickListener(v -> qrCamera.launch(null));
        view.findViewById(R.id.btnTypeCheckinCode).setOnClickListener(v -> showTypeCodeDialog());

        arrivalsAdapter = new CheckinAdapter(this::confirmGuest);

        RecyclerView rvArrivals = view.findViewById(R.id.rvArrivals);
        rvArrivals.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvArrivals.setAdapter(arrivalsAdapter);

        viewModel.getLlegadas().observe(getViewLifecycleOwner(), lista -> {
            arrivalsAdapter.setItems(lista);
            actualizarContador(lista);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.cargarDatos();
    }

    /** El check-in se confirma con un diálogo; el check-out se cobra (otra pestaña). */
    private void confirmGuest(CheckinGuest guest) {
        if (guest.isRegistrado()) return;

        new AlertDialog.Builder(requireContext())
                .setTitle("Registrar check-in")
                .setMessage("¿Confirmas el check-in de " + guest.getNombre() + "?")
                .setPositiveButton("Confirmar", (dialog, which) -> {
                    viewModel.confirmar(guest.getId());
                    Toast.makeText(requireContext(), "Check-in registrado", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void actualizarContador(List<CheckinGuest> lista) {
        int pendientes = 0;
        if (lista != null) {
            for (CheckinGuest g : lista) {
                if (!g.isRegistrado()) pendientes++;
            }
        }
        tvArrivalsCount.setText("Llegadas de hoy (" + pendientes + ")");
    }
}