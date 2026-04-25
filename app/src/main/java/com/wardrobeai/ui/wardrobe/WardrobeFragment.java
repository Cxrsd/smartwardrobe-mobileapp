package com.wardrobeai.ui.wardrobe;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.wardrobeai.R;
import com.wardrobeai.ui.additem.AddItemActivity;
import com.wardrobeai.ui.detail.ItemDetailActivity;
import com.wardrobeai.util.Constants;

public class WardrobeFragment extends Fragment {

    private WardrobeViewModel viewModel;
    private ClothingAdapter adapter;
    private View statusBar;
    private TextView tvSelectionCount;
    private FloatingActionButton fab;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_wardrobe, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(WardrobeViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rv_wardrobe);
        ChipGroup chipGroup = view.findViewById(R.id.chip_group_categories);
        fab = view.findViewById(R.id.fab_add);
        statusBar = view.findViewById(R.id.status_action_bar);
        tvSelectionCount = view.findViewById(R.id.tv_selection_count);

        Button btnFresh  = view.findViewById(R.id.btn_set_fresh);
        Button btnWorn   = view.findViewById(R.id.btn_set_worn);
        Button btnDirty  = view.findViewById(R.id.btn_set_dirty);
        Button btnCancel = view.findViewById(R.id.btn_cancel_selection);

        adapter = new ClothingAdapter(
                item -> {
                    Intent intent = new Intent(requireContext(), ItemDetailActivity.class);
                    intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, item.id);
                    startActivity(intent);
                },
                item -> viewModel.enterSelectionMode(item.id)
        );

        rv.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        rv.setAdapter(adapter);

        // чипы фильтра по категории
        addChip(chipGroup, "Все", null);
        for (int i = 0; i < Constants.CATEGORIES.length; i++) {
            addChip(chipGroup, Constants.CATEGORY_LABELS_RU[i], Constants.CATEGORIES[i]);
        }

        // список вещей
        viewModel.getItems().observe(getViewLifecycleOwner(), adapter::submitList);

        // режим выбора
        viewModel.getSelectionMode().observe(getViewLifecycleOwner(), inSelection -> {
            statusBar.setVisibility(inSelection ? View.VISIBLE : View.GONE);
            fab.setVisibility(inSelection ? View.GONE : View.VISIBLE);
            if (!inSelection) adapter.setSelectionMode(null);
        });

        viewModel.getSelectedIds().observe(getViewLifecycleOwner(), ids -> {
            adapter.setSelectionMode(ids.isEmpty() ? null : ids);
            tvSelectionCount.setText("Выбрано: " + ids.size());
        });

        // кнопки статуса
        btnFresh.setOnClickListener(v ->
                viewModel.updateStatusForSelected(Constants.STATUS_FRESH, () ->
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(requireContext(), "Отмечено: Свежая", Toast.LENGTH_SHORT).show())));

        btnWorn.setOnClickListener(v ->
                viewModel.updateStatusForSelected(Constants.STATUS_SLIGHTLY_WORN, () ->
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(requireContext(), "Отмечено: Ношеная", Toast.LENGTH_SHORT).show())));

        btnDirty.setOnClickListener(v ->
                viewModel.updateStatusForSelected(Constants.STATUS_DIRTY, () ->
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(requireContext(), "Отмечено: Грязная", Toast.LENGTH_SHORT).show())));

        btnCancel.setOnClickListener(v -> viewModel.exitSelectionMode());

        // кнопка добавления вещи
        fab.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddItemActivity.class)));
    }

    private void addChip(ChipGroup group, String label, String categoryValue) {
        Chip chip = new Chip(requireContext());
        chip.setText(label);
        chip.setCheckable(true);
        chip.setCheckedIconVisible(true);
        if (categoryValue == null) chip.setChecked(true);
        chip.setOnClickListener(v -> viewModel.setCategory(categoryValue));
        group.addView(chip);
    }
}
