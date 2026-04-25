package com.wardrobeai.ui.additem;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.wardrobeai.R;
import com.wardrobeai.util.ColorExtractor;
import com.wardrobeai.util.Constants;
import com.wardrobeai.util.ImageUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AddItemActivity extends AppCompatActivity {

    public static final String EXTRA_ITEM_ID = "item_id";

    private AddItemViewModel viewModel;

    private ImageView        ivPhoto;
    private EditText         etName, etNewTag;
    private TextInputEditText etTempMin, etTempMax;
    private Spinner          spinnerCategory;
    private ChipGroup        chipGroupStyle, chipGroupColor, chipGroupTags;
    private TextView         tvSelectedSeasons;
    private Button           btnSave, btnPickColor;

    // цвета читаются из ChipGroup при сохранении слушатель не нужен (multi-select)
    private String selectedStyle = Constants.STYLE_CASUAL;
    // индексы совпадают с Constants.SEASONS: WINTER, SPRING, SUMMER, AUTUMN, UNIVERSAL
    private final boolean[] selectedSeasons = new boolean[Constants.SEASONS.length];

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(),
                    uri -> { if (uri != null) handleImageSelected(uri); });

    private final ActivityResultLauncher<String> cameraPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> { if (granted) openGallery(); });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_item);

        viewModel = new ViewModelProvider(this).get(AddItemViewModel.class);

        bindViews();
        setupCategorySpinner();
        setupStyleChips();
        setupColorChips();
        setupSeasonsDefault();
        setupListeners();
        observeViewModel();

        long itemId = getIntent().getLongExtra(EXTRA_ITEM_ID, -1);
        if (itemId > 0) {
            viewModel.initEditMode(itemId);
            btnSave.setText("Сохранить изменения");
        }

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(itemId > 0 ? "Редактировать" : "Добавить вещь");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void bindViews() {
        ivPhoto           = findViewById(R.id.iv_add_photo);
        etName            = findViewById(R.id.et_item_name);
        etNewTag          = findViewById(R.id.et_new_tag);
        etTempMin         = findViewById(R.id.et_temp_min);
        etTempMax         = findViewById(R.id.et_temp_max);
        spinnerCategory   = findViewById(R.id.spinner_category);
        chipGroupStyle    = findViewById(R.id.chip_group_style);
        chipGroupColor    = findViewById(R.id.chip_group_color);
        chipGroupTags     = findViewById(R.id.chip_group_tags);
        tvSelectedSeasons = findViewById(R.id.tv_selected_seasons);
        btnPickColor      = findViewById(R.id.btn_pick_color);
        btnSave           = findViewById(R.id.btn_save_item);
    }

    private void setupCategorySpinner() {
        spinnerCategory.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Constants.CATEGORY_LABELS_RU));
    }

    private void setupStyleChips() {
        chipGroupStyle.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            Chip chip = group.findViewById(checkedIds.get(0));
            if (chip != null && chip.getTag() instanceof String)
                selectedStyle = (String) chip.getTag();
        });
        for (int i = 0; i < Constants.STYLES.length; i++) {
            addStyleChip(Constants.STYLES[i], Constants.STYLE_LABELS_RU[i],
                    Constants.STYLE_CASUAL.equals(Constants.STYLES[i]));
        }
    }

    private void setupColorChips() {
        for (int i = 0; i < Constants.COLORS.length; i++) {
            addColorChip(Constants.COLORS[i], Constants.COLOR_LABELS_RU[i],
                    "black".equals(Constants.COLORS[i]));
        }
    }

    private String getSelectedColors() {
        List<Integer> checkedIds = chipGroupColor.getCheckedChipIds();
        if (checkedIds.isEmpty()) return "black";
        StringBuilder sb = new StringBuilder();
        for (int id : checkedIds) {
            Chip chip = chipGroupColor.findViewById(id);
            if (chip != null && chip.getTag() instanceof String) {
                if (sb.length() > 0) sb.append(",");
                sb.append((String) chip.getTag());
            }
        }
        return sb.length() > 0 ? sb.toString() : "black";
    }

    private void setupSeasonsDefault() {
        selectedSeasons[4] = true;
        updateSeasonsDisplay();
    }

    private void setupListeners() {
        ivPhoto.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                cameraPermLauncher.launch(Manifest.permission.CAMERA);
            } else {
                openGallery();
            }
        });

        findViewById(R.id.btn_select_seasons).setOnClickListener(v -> showSeasonDialog());

        findViewById(R.id.btn_add_style).setOnClickListener(v ->
                showAddCustomDialog("стиль", input -> addStyleChip(input.toUpperCase(), input, true)));

        findViewById(R.id.btn_add_color).setOnClickListener(v ->
                showAddCustomDialog("цвет", input -> addColorChip(input.toLowerCase(), input, true)));

        findViewById(R.id.btn_add_tag).setOnClickListener(v -> {
            String tag = etNewTag.getText().toString().trim();
            if (!tag.isEmpty()) { addTagChip(tag, true); etNewTag.setText(""); }
        });

        // кнопка активна только после загрузки фото — bitmap хранится в tag кнопки
        btnPickColor.setEnabled(false);
        btnPickColor.setOnClickListener(v -> {
            Object tag = btnPickColor.getTag();
            if (!(tag instanceof Bitmap)) return;
            String colorKey = ColorExtractor.extractDominant((Bitmap) tag);
            selectColorChipByKey(colorKey);
            Toast.makeText(this, "Определён цвет: " + colorKey, Toast.LENGTH_SHORT).show();
        });

        btnSave.setOnClickListener(v -> saveItem());
    }

    private void observeViewModel() {
        viewModel.getEditItem().observe(this, item -> {
            if (item == null) return;
            etName.setText(item.name);

            for (int i = 0; i < Constants.CATEGORIES.length; i++) {
                if (Constants.CATEGORIES[i].equals(item.category)) { spinnerCategory.setSelection(i); break; }
            }

            // если стиль нестандартный - добавляем чип динамически
            boolean styleFound = false;
            for (int i = 0; i < chipGroupStyle.getChildCount(); i++) {
                Chip chip = (Chip) chipGroupStyle.getChildAt(i);
                if (item.style != null && item.style.equals(chip.getTag())) {
                    chip.setChecked(true); selectedStyle = item.style; styleFound = true; break;
                }
            }
            if (!styleFound && item.style != null) addStyleChip(item.style, item.style, true);

            if (item.color != null) {
                for (String colorKey : item.color.split(",")) selectColorChipByKey(colorKey.trim());
            }

            etTempMin.setText(String.valueOf(item.tempMin));
            etTempMax.setText(String.valueOf(item.tempMax));

            Arrays.fill(selectedSeasons, false);
            Constants.parseSeasonsInto(item.seasons, selectedSeasons);
            updateSeasonsDisplay();
        });

        viewModel.getItemUpdated().observe(this, updated -> {
            if (Boolean.TRUE.equals(updated)) {
                Toast.makeText(this, "Изменения сохранены!", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        viewModel.getClassification().observe(this, cls -> {
            if (cls == null) return;
            if (cls.category != null) {
                for (int i = 0; i < Constants.CATEGORIES.length; i++) {
                    if (Constants.CATEGORIES[i].equals(cls.category)) { spinnerCategory.setSelection(i); break; }
                }
            }
            if (cls.color != null) selectColorChipByKey(cls.color);
            etTempMin.setText(String.valueOf(cls.tempMin));
            etTempMax.setText(String.valueOf(cls.tempMax));
            if (cls.defaultSeasons != null && !cls.defaultSeasons.isEmpty()) {
                Arrays.fill(selectedSeasons, false);
                Constants.parseSeasonsInto(cls.defaultSeasons, selectedSeasons);
                updateSeasonsDisplay();
            }
            if (cls.tags != null) { for (String tag : cls.tags) addTagChip(tag, false); }
        });

        viewModel.getSavedItemId().observe(this, id -> {
            if (id != null && id > 0) { Toast.makeText(this, "Вещь сохранена!", Toast.LENGTH_SHORT).show(); finish(); }
        });

        viewModel.getError().observe(this, err -> {
            if (err != null) Toast.makeText(this, err, Toast.LENGTH_LONG).show();
        });
    }

    private void addStyleChip(String key, String label, boolean select) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setTag(key);   // key хранится в tag - по нему ищем при редактировании
        chip.setCheckable(true);
        chip.setChecked(select);
        chipGroupStyle.addView(chip);
        if (select) selectedStyle = key;
    }

    private void addColorChip(String key, String label, boolean select) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setTag(key);
        chip.setCheckable(true);
        chip.setChecked(select);
        chipGroupColor.addView(chip);
    }

    private void selectColorChipByKey(String key) {
        for (int i = 0; i < chipGroupColor.getChildCount(); i++) {
            Chip chip = (Chip) chipGroupColor.getChildAt(i);
            if (key.equals(chip.getTag())) { chip.setChecked(true); return; }
        }
        // цвет не из пресетов (ML Kit вернул что-то своё) - добавляем чип
        addColorChip(key, key, true);
    }

    private void addTagChip(String tag, boolean isUser) {
        Chip chip = new Chip(this);
        chip.setText(tag);
        chip.setCloseIconVisible(true);
        chip.setOnCloseIconClickListener(v -> chipGroupTags.removeView(chip));
        chipGroupTags.addView(chip);
    }

    private void showSeasonDialog() {
        // работаем с копией - отмена не меняет состояние
        boolean[] copy = Arrays.copyOf(selectedSeasons, selectedSeasons.length);
        new AlertDialog.Builder(this)
                .setTitle("Выберите сезоны")
                .setMultiChoiceItems(Constants.SEASON_LABELS_RU, copy,
                        (dialog, which, isChecked) -> copy[which] = isChecked)
                .setPositiveButton("Готово", (d, w) -> {
                    System.arraycopy(copy, 0, selectedSeasons, 0, copy.length);
                    updateSeasonsDisplay();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private interface OnInputConfirmed { void onConfirmed(String input); }

    private void showAddCustomDialog(String hint, OnInputConfirmed onConfirmed) {
        EditText et = new EditText(this);
        et.setHint("Введите " + hint);
        et.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("Свой " + hint)
                .setView(et)
                .setPositiveButton("Добавить", (d, w) -> {
                    String input = et.getText().toString().trim();
                    if (!input.isEmpty()) onConfirmed.onConfirmed(input);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void updateSeasonsDisplay() {
        tvSelectedSeasons.setText(Constants.seasonsLabel(Constants.buildSeasonsString(selectedSeasons)));
    }

    private void openGallery() { galleryLauncher.launch("image/*"); }

    private void handleImageSelected(Uri uri) {
        try {
            String path = ImageUtils.saveImageFromUri(this, uri);
            viewModel.setImagePath(path);
            Glide.with(this).load(path).centerCrop().into(ivPhoto);
            Bitmap bitmap = ImageUtils.loadBitmap(path);
            if (bitmap != null) {
                viewModel.classifyImage(bitmap);
                btnPickColor.setEnabled(true);
                btnPickColor.setTag(bitmap);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка загрузки фото", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveItem() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) { etName.setError("Введите название"); return; }

        int tempMin, tempMax;
        try {
            String minStr = etTempMin.getText() != null ? etTempMin.getText().toString().trim() : "";
            String maxStr = etTempMax.getText() != null ? etTempMax.getText().toString().trim() : "";
            tempMin = Integer.parseInt(minStr.isEmpty() ? "10" : minStr);
            tempMax = Integer.parseInt(maxStr.isEmpty() ? "30" : maxStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Введите корректный диапазон температур", Toast.LENGTH_SHORT).show();
            return;
        }
        if (tempMin >= tempMax) {
            Toast.makeText(this, "«от» должно быть меньше «до»", Toast.LENGTH_SHORT).show();
            return;
        }

        String category = Constants.CATEGORIES[spinnerCategory.getSelectedItemPosition()];
        String seasons  = Constants.buildSeasonsString(selectedSeasons);
        String colors   = getSelectedColors();

        if (viewModel.isEditMode()) {
            viewModel.updateItem(name, category, null, colors, selectedStyle, tempMin, tempMax, seasons);
            return;
        }

        List<String> tags = new ArrayList<>();
        for (int i = 0; i < chipGroupTags.getChildCount(); i++)
            tags.add(((Chip) chipGroupTags.getChildAt(i)).getText().toString());

        viewModel.saveItem(name, category, null, colors, selectedStyle, tempMin, tempMax, seasons, tags);
    }

    @Override
    public boolean onSupportNavigateUp() { finish(); return true; }
}
