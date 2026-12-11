package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.AiChatAdapter;
import com.example.hotelgo.client.viewmodel.AiChatViewModel;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.firestore.ChatIaFirestore;
import com.example.hotelgo.model.AiMessage;
import com.example.hotelgo.model.Hotel;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

/**
 * Asistente IA de búsqueda. Reutiliza el diseño del chat, pero no tiene reserva ni hotel: no usa la colección
 * "chats", ni al bot de recepción, ni avisa al administrador.
 */
public class AiChatFragment extends Fragment {

    private AiChatViewModel viewModel;
    private AiChatAdapter adapter;
    private RecyclerView list;
    private ListenerRegistration listener;
    private String uid;
    /** Las tarjetas dependen del catálogo y de los precios, que llegan después. */
    private final Runnable onCatalog = () -> {
        if (list != null) list.post(() -> { if (adapter != null) adapter.notifyDataSetChanged(); });
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(requireContext(), "Inicia sesión para usar el asistente", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        uid = user.getUid();
        viewModel = new ViewModelProvider(requireActivity()).get(AiChatViewModel.class);
        viewModel.bindUser(uid);

        ((TextView) view.findViewById(R.id.tvChatTitle)).setText("IA");
        ImageView avatar = view.findViewById(R.id.imgChatAvatar);
        avatar.setImageResource(R.drawable.ic_ai);
        avatar.setContentDescription("Asistente IA");
        view.findViewById(R.id.btnCall).setVisibility(View.GONE);
        view.findViewById(R.id.btnAttach).setVisibility(View.GONE);
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());

        list = view.findViewById(R.id.rvMessages);
        LinearLayoutManager layout = new LinearLayoutManager(requireContext());
        layout.setStackFromEnd(true);
        list.setLayoutManager(layout);
        adapter = new AiChatAdapter(HotelRepository::findById, new AiChatAdapter.Actions() {
            @Override public void onHotel(Hotel hotel) {
                Navigation.findNavController(view).navigate(R.id.hotelDetailFragment, detailArgs(hotel.getId()));
            }
            @Override public void onSeeAll() {
                Navigation.findNavController(view).navigate(R.id.searchFragment);
            }
        });
        list.setAdapter(adapter);

        // El chat no tiene barra inferior: el cuadro de texto se separa de la barra de gestos
        com.example.hotelgo.util.EdgeToEdgeUtils.applyBottomInset(view.findViewById(R.id.inputBar));
        EditText input = view.findViewById(R.id.etMessage);
        input.setHint("Ej.: hotel en Surco para 2 adultos");
        View send = view.findViewById(R.id.btnSend);
        send.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) return;
            if (text.length() > 500) {
                Toast.makeText(requireContext(), "El mensaje es demasiado largo", Toast.LENGTH_SHORT).show();
                return;
            }
            if (viewModel.send(uid, text, adapter.getMessages())) input.setText("");
        });

        View banner = view.findViewById(R.id.bannerChat);
        TextView bannerText = view.findViewById(R.id.tvBannerText);
        TextView retry = view.findViewById(R.id.tvBannerAction);
        retry.setText("Reintentar");
        retry.setOnClickListener(v -> viewModel.retry());
        TextView subtitle = view.findViewById(R.id.tvChatSubtitle);
        viewModel.getState().observe(getViewLifecycleOwner(), status -> {
            boolean thinking = status == AiChatViewModel.State.THINKING;
            boolean error = status == AiChatViewModel.State.ERROR;
            subtitle.setText(thinking ? "IA está escribiendo…" : "Asistente de búsqueda de hoteles");
            send.setEnabled(!thinking);
            send.setAlpha(thinking ? 0.5f : 1f);
            banner.setVisibility(error ? View.VISIBLE : View.GONE);
            retry.setVisibility(error ? View.VISIBLE : View.GONE);
            bannerText.setText(error ? "La IA no está disponible en este momento. Intenta de nuevo." : "");
        });
    }

    /** Argumentos con los que se abre el detalle al tocar una recomendación. */
    static Bundle detailArgs(int hotelId) {
        Bundle args = new Bundle();
        args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotelId);
        return args;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (uid == null) return;
        HotelRepository.addListener(onCatalog);
        RoomRepository.addListener(onCatalog);
        listener = ChatIaFirestore.escuchar(uid, new ChatIaFirestore.OnMensajes() {
            @Override public void onMensajes(@NonNull List<AiMessage> messages) {
                if (adapter == null || list == null) return;
                boolean grew = messages.size() > adapter.getItemCount();
                adapter.setMessages(messages);
                if (grew) list.scrollToPosition(messages.size() - 1);
            }
            @Override public void onError() {
                if (isAdded()) Toast.makeText(requireContext(), "No se pudo cargar tu conversación",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onStop() {
        super.onStop();
        HotelRepository.removeListener(onCatalog);
        RoomRepository.removeListener(onCatalog);
        if (listener != null) listener.remove();
        listener = null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        adapter = null;
        list = null;
    }
}
