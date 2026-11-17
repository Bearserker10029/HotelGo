package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ActivityAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.admin.viewmodel.AdminDashboardViewModel;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.CheckoutChargeRepository;
import com.example.hotelgo.firestore.CheckoutFirestore;
import com.example.hotelgo.model.PendingCheckout;
import com.google.firebase.firestore.ListenerRegistration;

/** Pestaña "Actividad": alerta de checkouts pendientes de cobro + actividad reciente. */
public class AdminDashboardActivityFragment extends Fragment {

    private AdminDashboardViewModel viewModel;
    private ActivityAdapter adapter;
    /** Registro del listener de Firestore; se guarda para poder quitarlo en onStop. */
    private ListenerRegistration checkoutsListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_dashboard_activity, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Scope de activity: mismo ViewModel que el host y las demás pestañas
        viewModel = new ViewModelProvider(requireActivity()).get(AdminDashboardViewModel.class);

        RecyclerView rvActivity = view.findViewById(R.id.rvActivity);
        rvActivity.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ActivityAdapter(requireContext(), item ->
                new AlertDialog.Builder(requireContext())
                        .setTitle(item.getTituloBadge())
                        .setMessage(item.getDescripcion() + "\n\n" + item.getTiempo())
                        .setPositiveButton("Cerrar", null)
                        .show());
        rvActivity.setAdapter(adapter);

        viewModel.getActividades().observe(getViewLifecycleOwner(),
                items -> adapter.setItems(items));

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading ->
                view.findViewById(R.id.rvActivity)
                        .setAlpha(Boolean.TRUE.equals(loading) ? 0.4f : 1f));

        // LiveData: alerta de checkout hecho desde la app, pendiente de cobro
        viewModel.getAlertasCheckout().observe(getViewLifecycleOwner(), alertas -> {
            View card = view.findViewById(R.id.cardCheckoutAlert);
            if (alertas == null || alertas.isEmpty()) {
                card.setVisibility(View.GONE);
                return;
            }
            PendingCheckout primera = alertas.get(0);
            card.setVisibility(View.VISIBLE);
            ((TextView) view.findViewById(R.id.tvCheckoutAlertTitle)).setText(alertas.size() == 1
                    ? "Checkout pendiente de cobro"
                    : alertas.size() + " checkouts pendientes de cobro");
            ((TextView) view.findViewById(R.id.tvCheckoutAlertBody)).setText(
                    primera.getGuestName() + " hizo checkout desde la app • "
                            + AdminUi.money(primera.getStayAmount()));
            card.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putInt(AdminCheckoutChargeFragment.ARG_CHECKOUT_ID, primera.getId());
                Navigation.findNavController(v)
                        .navigate(R.id.action_adminDashboardFragment_to_adminCheckoutChargeFragment, args);
            });
        });
    }

    /**
     * Lab 6 (diapositivas 48-49): mientras la pantalla está visible se escucha la colección "checkouts".
     * Cada cambio en Firestore (checkout nuevo o cobrado, desde cualquier celular) actualiza la alerta sola.
     */
    @Override
    public void onStart() {
        super.onStart();
        checkoutsListener = CheckoutFirestore.escucharDelHotel(AdminHotelRepository.getHotelId(), (id, checkout) -> {
            // AdminActivity puede haberlo sincronizado antes: se publica siempre para no perder la alerta
            CheckoutChargeRepository.syncFromFirestore(checkout);
            viewModel.publicarAlertas();
        });
    }

    /** Se quita el listener al salir de la pantalla: si no, sigue conectado en segundo plano y gasta batería. */
    @Override
    public void onStop() {
        super.onStop();
        if (checkoutsListener != null) {
            checkoutsListener.remove();
            checkoutsListener = null;
        }
    }
}
