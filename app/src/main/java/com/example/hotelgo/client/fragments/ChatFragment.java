package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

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

        LinearLayout messagesContainer = view.findViewById(R.id.messagesContainer);
        ScrollView chatScroll = view.findViewById(R.id.chatScroll);
        EditText etMessage = view.findViewById(R.id.etMessage);

        view.findViewById(R.id.btnSend).setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (TextUtils.isEmpty(text)) {
                return;
            }
            addSentMessage(messagesContainer, text);
            etMessage.setText("");
            chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
        });
    }

    private void addSentMessage(LinearLayout container, String text) {
        TextView bubble = new TextView(requireContext());
        bubble.setText(text);
        bubble.setBackgroundResource(R.drawable.bg_bubble_sent);
        bubble.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_ink));
        bubble.setTextSize(14);
        int padding = dpToPx(12);
        bubble.setPadding(padding, padding, padding, padding);
        bubble.setMaxWidth(dpToPx(260));

        LinearLayout.LayoutParams bubbleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bubbleParams.gravity = android.view.Gravity.END;
        bubbleParams.topMargin = dpToPx(14);
        bubble.setLayoutParams(bubbleParams);

        TextView timestamp = new TextView(requireContext());
        timestamp.setText(new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date()));
        timestamp.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray));
        timestamp.setTextSize(11);

        LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        timeParams.gravity = android.view.Gravity.END;
        timeParams.topMargin = dpToPx(4);
        timeParams.rightMargin = dpToPx(4);
        timestamp.setLayoutParams(timeParams);

        container.addView(bubble);
        container.addView(timestamp);
    }

    private int dpToPx(int dp) {
        float density = requireContext().getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
