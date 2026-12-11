package com.example.hotelgo.client.fragments;

import android.content.Context;
import android.content.SharedPreferences;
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
import com.example.hotelgo.adapter.ClientConversationAdapter;
import com.example.hotelgo.client.ClientActivity;
import com.example.hotelgo.data.ChatRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.firestore.ChatDto;
import com.example.hotelgo.firestore.ChatFirestore;
import com.example.hotelgo.model.ChatMessage;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Reservation;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Bandeja del cliente: conversaciones recientes de reservas activas, completadas o canceladas. */
public class ClientChatsFragment extends Fragment {

    private View root;
    private ClientConversationAdapter adapter;
    private ListenerRegistration chatsListener;
    private final Map<String, ChatDto> chats = new HashMap<>();

    private final Runnable refresh = () -> {
        if (isAdded() && root != null) showConversations();
    };
    private final Runnable refreshFromData = () -> {
        if (root != null) {
            root.removeCallbacks(refresh);
            root.post(refresh);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_chats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        root = view;

        RecyclerView rv = view.findViewById(R.id.rvList);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ClientConversationAdapter(requireContext(), this::openConversation);
        rv.setAdapter(adapter);
        showConversations();
    }

    @Override
    public void onStart() {
        super.onStart();
        ReservationRepository.addListener(refreshFromData);
        HotelRepository.addListener(refreshFromData);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        chatsListener = ChatFirestore.escucharChatsDelCliente(user.getUid(), (codigo, chat) -> {
            chats.put(codigo, chat);
            ChatRepository.setEstado(codigo, chat);
            refreshFromData.run();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        showConversations();
        updateBadge();
    }

    @Override
    public void onStop() {
        super.onStop();
        ReservationRepository.removeListener(refreshFromData);
        HotelRepository.removeListener(refreshFromData);
        if (chatsListener != null) chatsListener.remove();
        chatsListener = null;
    }

    @Override
    public void onDestroyView() {
        if (root != null) root.removeCallbacks(refresh);
        root = null;
        adapter = null;
        super.onDestroyView();
    }

    private void showConversations() {
        if (root == null || adapter == null || getContext() == null) return;
        List<ClientConversationAdapter.Entry> items = new ArrayList<>();
        for (Map.Entry<String, ChatDto> item : chats.entrySet()) {
            String code = item.getKey();
            ChatDto chat = item.getValue();
            Reservation reservation = ReservationRepository.findByCode(code);
            if (reservation == null) continue;

            int hotelId = chat != null && chat.getHotelId() > 0 ? chat.getHotelId() : reservation.getHotelId();
            Hotel hotel = HotelRepository.findById(hotelId);
            String hotelName = hotel != null && hotel.getName() != null ? hotel.getName() : "Hotel";
            items.add(new ClientConversationAdapter.Entry(code, hotelName, reservation, chat));
        }
        items.sort((a, b) -> Long.compare(timestampOf(b.resumen), timestampOf(a.resumen)));
        adapter.setItems(items);

        TextView empty = root.findViewById(R.id.tvListEmpty);
        empty.setText("Aún no tienes conversaciones. El chat se habilita cuando el hotel confirme tu reserva.");
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.rvList).setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        updateBadge(items);
    }

    private static long timestampOf(ChatDto chat) {
        return chat == null ? 0L : chat.getActualizadoEn();
    }

    private void openConversation(ClientConversationAdapter.Entry entry) {
        if (getContext() == null) return;
        long readAt = entry.resumen != null ? entry.resumen.getActualizadoEn() : System.currentTimeMillis();
        preferences().edit().putLong("chat_leido_" + entry.code, readAt).apply();
        showConversations();

        Bundle args = new Bundle();
        args.putString(ChatFragment.ARG_RESERVATION_CODE, entry.code);
        args.putString(ChatFragment.ARG_VIEWER, ChatMessage.FROM_CLIENT);
        args.putString(ChatFragment.ARG_TITLE, entry.hotelName);
        NavController nav = NavHostFragment.findNavController(this);
        nav.navigate(R.id.action_clientChatsFragment_to_chatFragment, args);
    }

    private SharedPreferences preferences() {
        return requireContext().getSharedPreferences(ClientActivity.PREFS_NAME, Context.MODE_PRIVATE);
    }

    private void updateBadge() {
        if (root == null || getContext() == null) return;
        List<ClientConversationAdapter.Entry> items = new ArrayList<>();
        for (Map.Entry<String, ChatDto> item : chats.entrySet()) {
            Reservation reservation = ReservationRepository.findByCode(item.getKey());
            if (reservation != null) {
                items.add(new ClientConversationAdapter.Entry(item.getKey(), "", reservation, item.getValue()));
            }
        }
        updateBadge(items);
    }

    private void updateBadge(List<ClientConversationAdapter.Entry> items) {
        if (getActivity() == null || getContext() == null) return;
        SharedPreferences prefs = preferences();
        int unread = 0;
        for (ClientConversationAdapter.Entry item : items) {
            ChatDto chat = item.resumen;
            if (chat == null) continue;
            long readAt = prefs.getLong("chat_leido_" + item.code, 0L);
            if (!ChatMessage.FROM_CLIENT.equals(chat.getUltimoEmisor())
                    && chat.getActualizadoEn() > readAt) unread++;
        }

        BottomNavigationView bottomNav = getActivity().findViewById(R.id.bottomNavClient);
        if (bottomNav == null) return;
        if (unread > 0) {
            bottomNav.getOrCreateBadge(R.id.clientChatsFragment).setNumber(unread);
        } else {
            bottomNav.removeBadge(R.id.clientChatsFragment);
        }
    }
}
