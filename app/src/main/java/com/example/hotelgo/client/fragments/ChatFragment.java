package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.client.adapters.ChatAdapter;
import com.example.hotelgo.client.data.ChatRepository;
import com.example.hotelgo.client.model.ChatMessage;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ChatFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnCall).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Llamando al hotel…", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.btnAttach).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show());

        RecyclerView rvMessages = view.findViewById(R.id.rvMessages);
        rvMessages.setLayoutManager(new LinearLayoutManager(requireContext()));
        ChatAdapter adapter = new ChatAdapter(ChatRepository.getConversation());
        rvMessages.setAdapter(adapter);
        rvMessages.scrollToPosition(adapter.getItemCount() - 1);

        EditText etMessage = view.findViewById(R.id.etMessage);

        view.findViewById(R.id.btnSend).setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (TextUtils.isEmpty(text)) {
                return;
            }
            String time = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());
            adapter.addMessage(new ChatMessage(ChatMessage.TYPE_SENT, text, time));
            etMessage.setText("");
            rvMessages.scrollToPosition(adapter.getItemCount() - 1);
        });
    }
}
