package com.example.hotelgo.client.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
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
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ChatAdapter;
import com.example.hotelgo.admin.AdminNotifications;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.ChatRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.model.ChatMessage;

/**
 * Chat privado cliente ↔ hotel de una reserva. Lo usan ambos roles: el cliente
 * (desde el detalle de su reserva) y el administrador (desde Mensajes o la reserva).
 */
public class ChatFragment extends Fragment {

    public static final String ARG_RESERVATION_CODE = "reservationCode";
    public static final String ARG_VIEWER = "viewer";
    public static final String ARG_TITLE = "title";
    public static final String ARG_PHONE = "phone";

    private static final String HOTEL_PHONE = "084123456";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments() != null ? getArguments() : new Bundle();
        String code = args.getString(ARG_RESERVATION_CODE, ReservationRepository.findById(1).getCode());
        String viewer = args.getString(ARG_VIEWER, ChatMessage.FROM_CLIENT);
        boolean isHotel = ChatMessage.FROM_HOTEL.equals(viewer);
        String phone = args.getString(ARG_PHONE, HOTEL_PHONE);

        ((TextView) view.findViewById(R.id.tvChatTitle)).setText(args.getString(ARG_TITLE, "Kuntur Wasi Boutique"));
        ((TextView) view.findViewById(R.id.tvChatSubtitle)).setText("Reserva " + code + " • activa");
        ((ImageView) view.findViewById(R.id.imgChatAvatar)).setImageResource(isHotel ? R.drawable.ic_person : R.drawable.ic_hotel);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnCall).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone))));

        view.findViewById(R.id.btnAttach).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show());

        RecyclerView rvMessages = view.findViewById(R.id.rvMessages);
        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        layoutManager.setStackFromEnd(true);
        rvMessages.setLayoutManager(layoutManager);
        ChatAdapter adapter = new ChatAdapter(ChatRepository.getConversation(code), viewer);
        rvMessages.setAdapter(adapter);

        EditText etMessage = view.findViewById(R.id.etMessage);

        view.findViewById(R.id.btnSend).setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (TextUtils.isEmpty(text)) {
                return;
            }
            // Se guarda en la conversación de la reserva con fecha y hora
            adapter.addMessage(ChatRepository.send(code, viewer, text));
            etMessage.setText("");
            rvMessages.scrollToPosition(adapter.getItemCount() - 1);
            // Si escribió el cliente, el hotel recibe la notificación en su canal default
            if (ChatMessage.FROM_CLIENT.equals(viewer)) {
                AdminNotifications.notifyNewChatMessage(requireContext(),
                        ProfileRepository.fullName(requireContext(), ProfileRepository.ROLE_CLIENT), code);
            }
        });
    }
}
