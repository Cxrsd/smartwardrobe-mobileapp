package com.wardrobeai.ui.main;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.wardrobeai.R;
import com.wardrobeai.WardrobeApp;
import com.wardrobeai.data.local.entity.ClothingItem;
import com.wardrobeai.data.remote.dto.ForecastResponse;
import com.wardrobeai.engine.LocalOutfitEngine;
import com.wardrobeai.util.Constants;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private HomeViewModel viewModel;

    private TextView             tvWeatherTemp, tvWeatherCondition, tvWeatherCity;
    private TextView             tvWeatherHumidity, tvWeatherWind;
    private View                 hsvForecast;
    private LinearLayout         llForecastSlots;
    private Spinner              spinnerContext;
    private CheckBox             cbExcludeRecent, cbUseForecast;
    private Button               btnGenerate;
    private ProgressBar          progressBar;
    private ChipGroup            chipGroupPriority, chipGroupExcluded;
    private AutoCompleteTextView etPriorityTag, etExcludedTag;
    private View                 layoutVariantControls;
    private TextView             tvVariantLabel;
    private Button               btnNextVariant;
    private RecyclerView         rvSuggestions;
    private SuggestionsAdapter   adapter;
    private Button               btnAccept;

    // autocomplete-адаптеры - обновляются при изменении тегов в БД
    private ArrayAdapter<String> tagCompletionAdapter;

    private final ActivityResultLauncher<String[]> locationPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean granted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                        || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                if (granted) requestLocation();
                else viewModel.loadWeather(55.75, 37.62); // нет разрешения -> фоллбэк на Москву
            });

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        bindViews(view);
        setupContext();
        setupAutocomplete();
        observeViewModel();
        setupListeners(view);
        checkLocationAndLoad();
    }

    // привязка view

    private void bindViews(View view) {
        tvWeatherTemp          = view.findViewById(R.id.tv_weather_temp);
        tvWeatherCondition     = view.findViewById(R.id.tv_weather_condition);
        tvWeatherCity          = view.findViewById(R.id.tv_weather_city);
        tvWeatherHumidity      = view.findViewById(R.id.tv_weather_humidity);
        tvWeatherWind          = view.findViewById(R.id.tv_weather_wind);
        hsvForecast            = view.findViewById(R.id.hsv_forecast);
        llForecastSlots        = view.findViewById(R.id.ll_forecast_slots);
        spinnerContext         = view.findViewById(R.id.spinner_context);
        cbExcludeRecent        = view.findViewById(R.id.cb_exclude_recent);
        cbUseForecast          = view.findViewById(R.id.cb_use_forecast);
        btnGenerate            = view.findViewById(R.id.btn_generate);
        progressBar            = view.findViewById(R.id.progress_bar);
        chipGroupPriority      = view.findViewById(R.id.chip_group_priority);
        chipGroupExcluded      = view.findViewById(R.id.chip_group_excluded);
        etPriorityTag          = view.findViewById(R.id.et_priority_tag);
        etExcludedTag          = view.findViewById(R.id.et_excluded_tag);
        layoutVariantControls  = view.findViewById(R.id.layout_variant_controls);
        tvVariantLabel         = view.findViewById(R.id.tv_variant_label);
        btnNextVariant         = view.findViewById(R.id.btn_next_variant);
        rvSuggestions          = view.findViewById(R.id.rv_suggestions);
        btnAccept              = view.findViewById(R.id.btn_accept);
    }

    private void setupContext() {
        spinnerContext.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, Constants.CONTEXT_LABELS_RU));

        adapter = new SuggestionsAdapter();
        rvSuggestions.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvSuggestions.setAdapter(adapter);
    }

    private void setupAutocomplete() {
        // пустой адаптер сначала — заполнится из наблюдателя getTagNames()
        tagCompletionAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
        etPriorityTag.setAdapter(tagCompletionAdapter);
        etExcludedTag.setAdapter(tagCompletionAdapter); // один адаптер, оба поля
    }

    // наблюдатели

    private void observeViewModel() {
        viewModel.getWeather().observe(getViewLifecycleOwner(), w -> {
            tvWeatherTemp.setText(String.format("%.0f°C", w.getTemp()));
            tvWeatherCondition.setText(w.getDescription());
            tvWeatherCity.setText(w.cityName);
            tvWeatherHumidity.setText("💧 " + w.getHumidity() + "%");
            tvWeatherWind.setText(String.format("💨 %.1f м/с", w.getWindSpeed()));
        });

        viewModel.getForecast().observe(getViewLifecycleOwner(), fc -> {
            if (fc != null && fc.list != null && !fc.list.isEmpty()) {
                buildForecastStrip(fc.list);
            }
        });

        viewModel.getCurrentSuggestions().observe(getViewLifecycleOwner(), suggestions -> {
            loadSuggestionItems(suggestions);
            btnAccept.setVisibility(View.VISIBLE);
            layoutVariantControls.setVisibility(View.VISIBLE);
        });

        viewModel.getVariantLabel().observe(getViewLifecycleOwner(), label ->
                tvVariantLabel.setText("Вариант " + label));

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            btnGenerate.setEnabled(!loading);
        });

        viewModel.getError().observe(getViewLifecycleOwner(), err -> {
            if (err != null) Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
        });

        viewModel.getOutfitSaved().observe(getViewLifecycleOwner(), saved -> {
            if (Boolean.TRUE.equals(saved)) {
                Toast.makeText(requireContext(), "Образ сохранён!", Toast.LENGTH_SHORT).show();
                btnAccept.setVisibility(View.GONE);
                layoutVariantControls.setVisibility(View.GONE);
            }
        });

        viewModel.getPriorityTags().observe(getViewLifecycleOwner(), tags ->
                rebuildTagChips(chipGroupPriority, tags, false));

        viewModel.getExcludedTags().observe(getViewLifecycleOwner(), tags ->
                rebuildTagChips(chipGroupExcluded, tags, true));

        // все теги из БД -> автодополнение
        viewModel.getTagNames().observe(getViewLifecycleOwner(), names -> {
            tagCompletionAdapter.clear();
            if (names != null) tagCompletionAdapter.addAll(names);
            tagCompletionAdapter.notifyDataSetChanged();
        });
    }

    // обработчики

    private void setupListeners(View view) {
        btnGenerate.setOnClickListener(v -> {
            viewModel.setUseForecast(cbUseForecast.isChecked());
            String context = Constants.CONTEXTS[spinnerContext.getSelectedItemPosition()];
            viewModel.generateOutfit(context, cbExcludeRecent.isChecked());
        });

        btnNextVariant.setOnClickListener(v -> viewModel.nextVariant());

        btnAccept.setOnClickListener(v -> {
            String context = Constants.CONTEXTS[spinnerContext.getSelectedItemPosition()];
            EditText etName = new EditText(requireContext());
            etName.setHint("Название образа");
            etName.setSingleLine(true);
            new AlertDialog.Builder(requireContext())
                    .setTitle("Сохранить образ")
                    .setView(etName)
                    .setPositiveButton("Сохранить", (d, w) ->
                            viewModel.acceptOutfit(etName.getText().toString(), context))
                    .setNegativeButton("Отмена", null)
                    .show();
        });

        view.findViewById(R.id.btn_add_priority_tag).setOnClickListener(v -> {
            String tag = etPriorityTag.getText().toString().trim();
            if (!tag.isEmpty()) { viewModel.addPriorityTag(tag); etPriorityTag.setText(""); }
        });

        view.findViewById(R.id.btn_add_excluded_tag).setOnClickListener(v -> {
            String tag = etExcludedTag.getText().toString().trim();
            if (!tag.isEmpty()) { viewModel.addExcludedTag(tag); etExcludedTag.setText(""); }
        });

        // выбор из выпадающего списка тоже считается добавлением
        etPriorityTag.setOnItemClickListener((parent, v, pos, id) -> {
            String tag = (String) parent.getItemAtPosition(pos);
            viewModel.addPriorityTag(tag);
            etPriorityTag.setText("");
        });
        etExcludedTag.setOnItemClickListener((parent, v, pos, id) -> {
            String tag = (String) parent.getItemAtPosition(pos);
            viewModel.addExcludedTag(tag);
            etExcludedTag.setText("");
        });
    }

    // полоса прогноза

    private void buildForecastStrip(List<ForecastResponse.Slot> slots) {
        llForecastSlots.removeAllViews();
        Context ctx = requireContext();
        int dp8 = dp(8), dp4 = dp(4);

        for (ForecastResponse.Slot slot : slots) {
            // время вида "12:00"
            String hour = slot.dtTxt != null && slot.dtTxt.length() >= 16
                    ? slot.dtTxt.substring(11, 16) : "--:--";

            LinearLayout cell = new LinearLayout(ctx);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setPadding(dp8, dp4, dp8, dp4);

            TextView tvHour = new TextView(ctx);
            tvHour.setText(hour);
            tvHour.setTextSize(11);
            tvHour.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);

            TextView tvEmoji = new TextView(ctx);
            tvEmoji.setText(slot.conditionEmoji());
            tvEmoji.setTextSize(16);
            tvEmoji.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);

            TextView tvTemp = new TextView(ctx);
            tvTemp.setText(String.format("%.0f°", slot.getTemp()));
            tvTemp.setTextSize(11);
            tvTemp.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);

            cell.addView(tvHour);
            cell.addView(tvEmoji);
            cell.addView(tvTemp);
            llForecastSlots.addView(cell);
        }

        hsvForecast.setVisibility(View.VISIBLE);
    }

    private int dp(int value) {
        return (int) (value * requireContext().getResources().getDisplayMetrics().density);
    }

    // чипы тегов

    private void rebuildTagChips(ChipGroup group, List<String> tags, boolean isExcluded) {
        group.removeAllViews();
        if (tags == null) return;
        for (String tag : tags) {
            Chip chip = new Chip(requireContext());
            chip.setText(tag);
            chip.setCloseIconVisible(true);
            chip.setChipBackgroundColorResource(
                    isExcluded ? R.color.chip_ml : R.color.chip_user);
            chip.setOnCloseIconClickListener(v -> {
                if (isExcluded) viewModel.removeExcludedTag(tag);
                else            viewModel.removePriorityTag(tag);
            });
            group.addView(chip);
        }
    }

    // загрузка вещей для отображения подсказок

    private void loadSuggestionItems(List<LocalOutfitEngine.Suggestion> suggestions) {
        WardrobeApp app = (WardrobeApp) requireActivity().getApplication();
        new Thread(() -> {
            SuggestionsAdapter.SuggestionDisplay[] displays =
                    new SuggestionsAdapter.SuggestionDisplay[suggestions.size()];
            for (int i = 0; i < suggestions.size(); i++) {
                ClothingItem item = app.getDatabase().clothingItemDao()
                        .getByIdSync(suggestions.get(i).itemId);
                displays[i] = new SuggestionsAdapter.SuggestionDisplay(item, suggestions.get(i).slot);
            }
            requireActivity().runOnUiThread(() -> adapter.setItems(displays));
        }).start();
    }

    // геолокация

    private void checkLocationAndLoad() {
        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            requestLocation();
        } else {
            locationPermLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void requestLocation() {
        try {
            LocationServices.getFusedLocationProviderClient(requireActivity())
                    .getLastLocation()
                    .addOnSuccessListener(loc -> {
                        if (loc != null) viewModel.loadWeather(loc.getLatitude(), loc.getLongitude());
                        else             viewModel.loadWeather(55.75, 37.62); // loc == null -> фоллбэк на Москву
                    });
        } catch (SecurityException e) {
            viewModel.loadWeather(55.75, 37.62); // SecurityException -> фоллбэк на Москву
        }
    }

    // адаптер подсказок

    static class SuggestionsAdapter extends RecyclerView.Adapter<SuggestionsAdapter.VH> {

        static class SuggestionDisplay {
            ClothingItem item; String slot;
            SuggestionDisplay(ClothingItem item, String slot) { this.item = item; this.slot = slot; }
        }

        private SuggestionDisplay[] items = new SuggestionDisplay[0];

        void setItems(SuggestionDisplay[] items) { this.items = items; notifyDataSetChanged(); }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_suggestion, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            SuggestionDisplay d = items[position];
            h.tvSlot.setText(slotLabel(d.slot));
            h.tvName.setText(d.item != null ? d.item.name : "?");
            if (d.item != null && d.item.imagePath != null)
                Glide.with(h.ivPhoto).load(d.item.imagePath).centerCrop().into(h.ivPhoto);
        }

        @Override public int getItemCount() { return items.length; }

        private static String slotLabel(String slot) {
            if (slot == null) return "";
            switch (slot) {
                case "TOP":       return "Верх";
                case "BOTTOM":    return "Низ";
                case "SHOES":     return "Обувь";
                case "OUTERWEAR": return "Верхняя";
                default:          return slot;
            }
        }

        static class VH extends RecyclerView.ViewHolder {
            ImageView ivPhoto; TextView tvSlot, tvName;
            VH(View v) { super(v);
                ivPhoto = v.findViewById(R.id.iv_suggestion_photo);
                tvSlot  = v.findViewById(R.id.tv_suggestion_slot);
                tvName  = v.findViewById(R.id.tv_suggestion_name);
            }
        }
    }
}
