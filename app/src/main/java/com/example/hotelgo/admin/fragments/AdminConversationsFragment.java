package com.example.hotelgo.admin.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ConversationAdapter;
import com.example.hotelgo.admin.AdminUi;
import com.example.hotelgo.client.fragments.ChatFragment;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.data.ChatRepository;
import com.example.hotelgo.firestore.ChatFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.ChatMessage;

import java.util.List;

/** Mensajes de los clientes con reserva activa (desde la confirmación hasta el checkout). */
public class AdminConversationsFragment extends Fragment {

    private View root;
    private ListenerRegistration chatsListener;
    private final Runnable refresh = () -> {
        if (isAdded() && root != null) showConversations();
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.admin_list_screen, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;
        AdminUi.bindTopBar(view, "Mensajes", "Clientes con reserva activa");
    }

    @Override
    public void onResume() {
        super.onResume();
        // Al volver de un chat se actualiza el último mensaje de cada conversación
        showConversations();
    }

    @Override
    public void onStart() {
        super.onStart();
        // Tiempo real: último mensaje y "Requiere atención" se actualizan solos, aunque escriba otro celular
        BookingRepository.addListener(refreshFromBookings); // las reservas activas llegan de Firestore
        chatsListener = ChatFirestore.escucharChats(AdminHotelRepository.getHotelId(), (codigo, chat) -> {
            ChatRepository.setEstado(codigo, chat);
            if (root != null) {
                root.removeCallbacks(refresh);
                root.post(refresh); // un solo repintado aunque lleguen varios documentos juntos
            }
        });
    }

    @Override
    public void onStop() {
        super.onStop();
        BookingRepository.removeListener(refreshFromBookings);
        if (chatsListener != null) chatsListener.remove();
        chatsListener = null;
    }

    private final Runnable refreshFromBookings = () -> {
        if (root != null) {
            root.removeCallbacks(refresh);
            root.post(refresh);
        }
    };

    /** Abre el chat de una reserva visto desde el hotel. */
    public static Bundle chatArgs(Booking booking) {
        Bundle args = new Bundle();
        args.putString(ChatFragment.ARG_RESERVATION_CODE, booking.getCodigo());
        args.putString(ChatFragment.ARG_VIEWER, ChatMessage.FROM_HOTEL);
        args.putString(ChatFragment.ARG_TITLE, booking.getHuesped());
        args.putString(ChatFragment.ARG_PHONE, booking.getTelefono());
        return args;
    }

    private void showConversations() {
        NavController nav = NavHostFragment.findNavController(this);
        List<Booking> active = BookingRepository.getActive();

        RecyclerView rv = root.findViewById(R.id.rvList);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new ConversationAdapter(active, booking ->
                nav.navigate(R.id.action_adminConversationsFragment_to_adminChatFragment, chatArgs(booking))));

        TextView empty = root.findViewById(R.id.tvListEmpty);
        empty.setText("No hay clientes con reservas activas en este momento.");
        empty.setVisibility(active.isEmpty() ? View.VISIBLE : View.GONE);
        rv.setVisibility(active.isEmpty() ? View.GONE : View.VISIBLE);
    }
}
