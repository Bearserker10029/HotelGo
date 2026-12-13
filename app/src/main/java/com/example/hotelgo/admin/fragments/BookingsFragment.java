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
import androidx.core.util.Pair;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import java.util.List;
import com.example.hotelgo.model.PendingCheckout;
import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.admin.AdminHeader;
import com.example.hotelgo.adapter.BookingAdapter;
import com.example.hotelgo.admin.viewmodel.AdminBookingsViewModel;
import com.example.hotelgo.model.Booking;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.badge.BadgeUtils;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Locale;

public class BookingsFragment extends Fragment {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE; // "yyyy-MM-dd"
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM", Locale.getDefault());

    private AdminBookingsViewModel viewModel;
    private BookingAdapter adapter;

    public BookingsFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_bookings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        AdminHeader.bind(view, "Reservas");

        viewModel = new ViewModelProvider(this).get(AdminBookingsViewModel.class);

        RecyclerView rvBookings = view.findViewById(R.id.rvBookings);
        rvBookings.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new BookingAdapter(Collections.emptyList(), requireContext(),
                new BookingAdapter.OnBookingClickListener() {
                    @Override
                    public void onBookingClick(Booking booking) {
                        Bundle args = new Bundle();
                        args.putInt(AdminReservationDetailHostFragment.ARG_BOOKING_ID, booking.getId());
                        Navigation.findNavController(view).navigate(R.id.action_adminBookingsFragment_to_adminReservationDetailFragment, args);
                    }

                    @Override
                    public void onCallClick(Booking booking) {
                        String telefono = booking.getTelefono() == null ? "" : booking.getTelefono().trim();
                        if (telefono.isEmpty()) {
                            Toast.makeText(requireContext(), "Este huésped no registró un teléfono",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        startActivity(new android.content.Intent(android.content.Intent.ACTION_DIAL,
                                android.net.Uri.parse("tel:" + telefono)));
                    }
                });
        rvBookings.setAdapter(adapter);

        // LiveData: lista filtrada (estado + búsqueda + rango de fechas) calculada en el ViewModel
        viewModel.getVisibles().observe(getViewLifecycleOwner(), lista -> {
            adapter.setItems(lista);
            boolean vacia = lista == null || lista.isEmpty();
            rvBookings.setVisibility(vacia ? View.GONE : View.VISIBLE);
            view.findViewById(R.id.tvEmpty).setVisibility(vacia ? View.VISIBLE : View.GONE);
        });

        view.findViewById(R.id.tabAll).setOnClickListener(v -> { selectTab(view, R.id.tabAll); viewModel.setEstado("all"); });
        view.findViewById(R.id.tabPending).setOnClickListener(v -> { selectTab(view, R.id.tabPending); viewModel.setEstado("pending"); });
        view.findViewById(R.id.tabConfirmed).setOnClickListener(v -> { selectTab(view, R.id.tabConfirmed); viewModel.setEstado("confirmed"); });
        view.findViewById(R.id.tabCancelled).setOnClickListener(v -> { selectTab(view, R.id.tabCancelled); viewModel.setEstado("cancelled"); });

        view.findViewById(R.id.btnDateRange).setOnClickListener(v -> showDateRangePicker(view));

        // Botones de rango rápido
        view.findViewById(R.id.btnThisWeek).setOnClickListener(v ->
                aplicarRango(view, inicioDeSemana(LocalDate.now()), LocalDate.now()));
        view.findViewById(R.id.btnThisMonth).setOnClickListener(v ->
                aplicarRango(view, LocalDate.now().withDayOfMonth(1), LocalDate.now()));
        view.findViewById(R.id.btnLastWeek).setOnClickListener(v -> {
            LocalDate inicioEstaSemana = inicioDeSemana(LocalDate.now());
            aplicarRango(view, inicioEstaSemana.minusWeeks(1), inicioEstaSemana.minusDays(1));
        });

        // Buscador en vivo
        EditText etSearch = view.findViewById(R.id.etSearchBooking);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setQuery(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // NUEVO: FAB "Checkout pendiente" con badge (alerta de checkout del plan)
        configurarFabCheckout(view);

        restaurarFiltrosGuardados(view);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refleja confirmaciones o cancelaciones hechas en el detalle
        viewModel.cargarDatos();
    }

    /**
     * NUEVO: FAB flotante con BadgeDrawable que muestra cuántos checkouts reportados
     * por los clientes desde la app aún no se cobran. Tap → navega a la pantalla de
     * cobro (AdminCheckoutChargeFragment); si hay varios, primero pregunta cuál.
     */
    @androidx.annotation.OptIn(markerClass = com.google.android.material.badge.ExperimentalBadgeUtils.class)
    private void configurarFabCheckout(View view) {
        FloatingActionButton fabCheckout = view.findViewById(R.id.fabCheckoutPendiente);

        // Badge rojo con el número de pendientes (máx 2 dígitos)
        BadgeDrawable badge = BadgeDrawable.create(requireContext());
        badge.setBackgroundColor(getResources().getColor(R.color.hg_red, null));
        badge.setBadgeTextColor(android.graphics.Color.WHITE);
        badge.setMaxCharacterCount(2);
        BadgeUtils.attachBadgeDrawable(badge, fabCheckout);

        // El FAB solo es visible cuando hay checkouts pendientes
        viewModel.getPendientesCheckout().observe(getViewLifecycleOwner(), n -> {
            if (n == null || n == 0) {
                fabCheckout.hide();
            } else {
                badge.setNumber(n);
                fabCheckout.show();
            }
        });

        fabCheckout.setOnClickListener(v -> {
            List<PendingCheckout> pendientes = CheckoutChargeRepository.getAppAlerts();
            if (pendientes.isEmpty()) {
                Snackbar.make(v, "No hay checkouts pendientes", Snackbar.LENGTH_SHORT).show();
                return;
            }
            if (pendientes.size() == 1) {
                abrirCobro(v, pendientes.get(0).getId());
                return;
            }
            // Con varios pendientes, el admin elige a quién cobrar: cada checkout se cobra por separado
            String[] opciones = new String[pendientes.size()];
            for (int i = 0; i < opciones.length; i++) {
                PendingCheckout c = pendientes.get(i);
                opciones[i] = c.getGuestName() + " • " + c.getReservationCode() + "\n" + AdminUi.money(c.getTotal());
            }
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("¿Qué checkout vas a cobrar?")
                    .setItems(opciones, (dialog, i) -> abrirCobro(v, pendientes.get(i).getId()))
                    .setNegativeButton("Cancelar", null)
                    .show();
        });
    }

    /** Pantalla de cobro (no el detalle de la reserva) de ese checkout. */
    private void abrirCobro(View v, int checkoutId) {
        Bundle args = new Bundle();
        args.putInt(AdminCheckoutChargeFragment.ARG_CHECKOUT_ID, checkoutId);
        Navigation.findNavController(v)
                .navigate(R.id.action_adminBookingsFragment_to_adminCheckoutChargeFragment, args);
    }

    private void selectTab(View root, int selectedId) {
        int[] tabIds = {R.id.tabAll, R.id.tabPending, R.id.tabConfirmed, R.id.tabCancelled};
        for (int id : tabIds) {
            root.findViewById(id).setBackgroundResource(id == selectedId ? R.drawable.bg_tab_active : 0);
        }
    }
    private void restaurarFiltrosGuardados(View view) {
        String est = viewModel.getEstadoActual();
        int tabId;
        switch (est) {
            case "pending":   tabId = R.id.tabPending;   break;
            case "confirmed": tabId = R.id.tabConfirmed; break;
            case "cancelled": tabId = R.id.tabCancelled; break;
            default:          tabId = R.id.tabAll;       break;
        }
        selectTab(view, tabId);

        TextView tv = view.findViewById(R.id.tvDateRange);
        String iniIso = viewModel.getFechaInicioActual();
        String finIso = viewModel.getFechaFinActual();
        if (iniIso == null || finIso == null) {
            tv.setText("Todas las fechas");
        } else {
            LocalDate ini = LocalDate.parse(iniIso, ISO);
            LocalDate fin = LocalDate.parse(finIso, ISO);
            tv.setText("Del " + ini.format(DISPLAY) + " al " + fin.format(DISPLAY));
        }
        View tabSeleccionado = view.findViewById(tabId);
        android.widget.HorizontalScrollView tabsScroll = view.findViewById(R.id.tabsScroll);
        tabSeleccionado.post(() -> tabsScroll.smoothScrollTo(tabSeleccionado.getLeft(), 0));
    }

    /**
     * Calendario de rango de Material: toca una fecha, luego otra, y presiona ACEPTAR.
     * Los millis del picker representan medianoche UTC de la fecha elegida, por eso se
     * interpretan con ZoneOffset.UTC: así la fecha coincide con lo que se ve en pantalla.
     */
    private void showDateRangePicker(View view) {
        MaterialDatePicker<Pair<Long, Long>> picker = MaterialDatePicker.Builder
                .dateRangePicker()
                .setTitleText("Selecciona el rango de fechas")
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            if (selection == null || selection.first == null || selection.second == null) return;
            LocalDate ini = millisALocalDate(selection.first);
            LocalDate fin = millisALocalDate(selection.second);
            aplicarRango(view, ini, fin);
        });

        picker.show(getChildFragmentManager(), "RANGO_FECHAS");
    }

    /** Aplica el rango al ViewModel y actualiza el texto del selector. */
    private void aplicarRango(View view, LocalDate ini, LocalDate fin) {
        viewModel.setRangoFechas(ini.format(ISO), fin.format(ISO));
        TextView tv = view.findViewById(R.id.tvDateRange);
        tv.setText("Del " + ini.format(DISPLAY) + " al " + fin.format(DISPLAY));
    }

    private static LocalDate inicioDeSemana(LocalDate fecha) {
        // Lunes como primer día de la semana (ISO)
        return fecha.with(DayOfWeek.MONDAY);
    }

    private static LocalDate millisALocalDate(long millis) {
        return Instant.ofEpochMilli(millis)
                .atZone(ZoneOffset.UTC)
                .toLocalDate();
    }
}