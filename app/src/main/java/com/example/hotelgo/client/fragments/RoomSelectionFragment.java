package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.client.adapters.RoomAdapter;
import com.example.hotelgo.client.data.RoomRepository;

public class RoomSelectionFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_room_selection, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnEdit).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Próximamente", Toast.LENGTH_SHORT).show());

        RecyclerView rv = view.findViewById(R.id.rvRooms);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        int hotelId = getArguments() != null ? getArguments().getInt(HotelDetailFragment.ARG_HOTEL_ID, 1) : 1;
        rv.setAdapter(new RoomAdapter(RoomRepository.getRooms(hotelId), room -> {
            Bundle args = new Bundle();
            args.putInt(HotelDetailFragment.ARG_HOTEL_ID, hotelId);
            args.putInt(ConfirmReservationFragment.ARG_ROOM_ID, room.getId());
            Navigation.findNavController(view)
                    .navigate(R.id.action_roomSelectionFragment_to_confirmReservationFragment, args);
        }));
    }
}
