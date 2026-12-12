package com.example.hotelgo.client.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.example.hotelgo.R;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/** Búsqueda uniforme con ViewPager2: resultados y criterios editables. */
public class SearchFragment extends Fragment {
    private ViewPager2 pager;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.client_search, container, false);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        view.findViewById(R.id.btnSearchBack).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
        pager = view.findViewById(R.id.pagerSearch);
        pager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull @Override public Fragment createFragment(int position) {
                return position == 0 ? new SearchResultsFragment() : new SearchPreferencesFragment();
            }
            @Override public int getItemCount() { return 2; }
        });
        TabLayout tabs = view.findViewById(R.id.tabsSearch);
        new TabLayoutMediator(tabs, pager, (tab, position) ->
                tab.setText(position == 0 ? "Hoteles" : "Fechas y huéspedes")).attach();
    }
    public void showResults() { if (pager != null) pager.setCurrentItem(0, true); }
}
