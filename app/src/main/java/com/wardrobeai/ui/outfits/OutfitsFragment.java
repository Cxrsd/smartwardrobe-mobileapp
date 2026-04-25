package com.wardrobeai.ui.outfits;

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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.wardrobeai.R;
import com.wardrobeai.data.local.entity.Outfit;

public class OutfitsFragment extends Fragment {

    private OutfitsViewModel viewModel;
    private OutfitAdapter adapter;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_outfits, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(OutfitsViewModel.class);

        RecyclerView rv  = view.findViewById(R.id.rv_outfits);
        TextView tvEmpty = view.findViewById(R.id.tv_outfits_empty);

        adapter = new OutfitAdapter(
                outfit -> viewModel.toggleFavorite(outfit),
                outfit -> confirmDelete(outfit),
                outfit -> viewModel.loadOutfitItems(outfit.id)
        );

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        // список образов
        viewModel.getOutfits().observe(getViewLifecycleOwner(), outfits -> {
            adapter.submitList(outfits);
            tvEmpty.setVisibility(outfits.isEmpty() ? View.VISIBLE : View.GONE);
            // запускаем загрузку миниатюр для каждого образа
            for (Outfit o : outfits) viewModel.loadOutfitItems(o.id);
        });

        // когда данные вещей загружены — передаём в адаптер
        viewModel.getOutfitItemsLoaded().observe(getViewLifecycleOwner(), pair -> {
            if (pair != null) adapter.setOutfitItems(pair.first, pair.second);
        });
    }

    private void confirmDelete(Outfit outfit) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Удалить образ?")
                .setPositiveButton("Удалить", (d, w) -> viewModel.deleteOutfit(outfit))
                .setNegativeButton("Отмена", null)
                .show();
    }
}
