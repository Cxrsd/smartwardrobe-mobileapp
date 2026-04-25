package com.wardrobeai.ui.detail;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.wardrobeai.R;
import com.wardrobeai.data.local.entity.ContextCount;
import com.wardrobeai.data.local.entity.Tag;
import com.wardrobeai.util.Constants;

import java.util.List;

public class ItemDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ITEM_ID = "item_id";

    private ItemDetailViewModel viewModel;
    private long itemId;

    // кнопки статуса
    private Button btnStatusFresh, btnStatusWorn, btnStatusDirty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_item_detail);

        viewModel = new ViewModelProvider(this).get(ItemDetailViewModel.class);
        itemId = getIntent().getLongExtra(EXTRA_ITEM_ID, -1);
        if (itemId < 0) { finish(); return; }
        viewModel.loadItem(itemId);

        ImageView ivPhoto        = findViewById(R.id.iv_detail_photo);
        TextView tvName          = findViewById(R.id.tv_detail_name);
        TextView tvCategory      = findViewById(R.id.tv_detail_category);
        TextView tvStyle         = findViewById(R.id.tv_detail_style);
        TextView tvWarmth        = findViewById(R.id.tv_detail_warmth);
        TextView tvSeason        = findViewById(R.id.tv_detail_season);
        TextView tvColor         = findViewById(R.id.tv_detail_color);
        TextView tvWornCount     = findViewById(R.id.tv_detail_worn_count);
        TextView tvContextStats  = findViewById(R.id.tv_detail_context_stats);
        ChipGroup chipGroupTags  = findViewById(R.id.chip_group_detail_tags);
        EditText etNewTag        = findViewById(R.id.et_detail_new_tag);
        Button btnAddTag         = findViewById(R.id.btn_detail_add_tag);
        Button btnEdit           = findViewById(R.id.btn_detail_edit);
        Button btnDelete         = findViewById(R.id.btn_detail_delete);
        btnStatusFresh           = findViewById(R.id.btn_status_fresh);
        btnStatusWorn            = findViewById(R.id.btn_status_worn);
        btnStatusDirty           = findViewById(R.id.btn_status_dirty);

        // данные вещи
        viewModel.getItem().observe(this, item -> {
            if (item == null) return;

            tvName.setText(item.name);
            tvCategory.setText("Категория: " + item.category);
            tvStyle.setText("Стиль: " + item.style);
            tvWarmth.setText("Температура: " + item.tempMin + "°C — " + item.tempMax + "°C");
            tvSeason.setText("Сезоны: " + Constants.seasonsLabel(item.seasons));
            tvColor.setText("Цвет: " + item.color);
            tvWornCount.setText("В образах: " + item.timesSelected);

            if (item.imagePath != null)
                Glide.with(this).load(item.imagePath).centerCrop().into(ivPhoto);

            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(item.name);
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }

            highlightStatus(item.status);
        });

        // наблюдатель тегов
        viewModel.getTags().observe(this, tags -> {
            chipGroupTags.removeAllViews();
            for (Tag tag : tags) {
                Chip chip = new Chip(this);
                chip.setText(tag.name);
                chip.setCloseIconVisible(true);
                chip.setChipBackgroundColorResource(
                        Constants.TAG_SOURCE_ML.equals(tag.source) ? R.color.chip_ml : R.color.chip_user);
                chip.setOnCloseIconClickListener(v -> viewModel.deleteTag(tag));
                chipGroupTags.addView(chip);
            }
        });

        // статистика контекстов
        viewModel.getContextStats().observe(this, stats -> {
            if (stats == null || stats.isEmpty()) {
                tvContextStats.setText("Нет истории ношения");
            } else {
                StringBuilder sb = new StringBuilder("По контекстам: ");
                for (ContextCount cc : stats)
                    sb.append(cc.context).append("×").append(cc.cnt).append("  ");
                tvContextStats.setText(sb.toString().trim());
            }
        });

        viewModel.getDeleted().observe(this, del -> { if (del) finish(); });

        // кнопки статуса (3 состояния)
        btnStatusFresh.setOnClickListener(v -> setStatus(Constants.STATUS_FRESH));
        btnStatusWorn.setOnClickListener(v  -> setStatus(Constants.STATUS_SLIGHTLY_WORN));
        btnStatusDirty.setOnClickListener(v -> setStatus(Constants.STATUS_DIRTY));

        // редактирование
        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(this,
                    com.wardrobeai.ui.additem.AddItemActivity.class);
            intent.putExtra(com.wardrobeai.ui.additem.AddItemActivity.EXTRA_ITEM_ID, itemId);
            startActivity(intent);
        });

        // добавление тега
        btnAddTag.setOnClickListener(v -> {
            String tag = etNewTag.getText().toString().trim();
            if (!tag.isEmpty()) {
                viewModel.addUserTag(itemId, tag);
                etNewTag.setText("");
            }
        });

        // удаление
        btnDelete.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Удалить вещь?")
                        .setMessage("Это действие нельзя отменить")
                        .setPositiveButton("Удалить", (d, w) -> {
                            var item = viewModel.getItem().getValue();
                            if (item != null) viewModel.deleteItem(item);
                        })
                        .setNegativeButton("Отмена", null)
                        .show());
    }

    private void setStatus(String status) {
        viewModel.setStatus(itemId, status);
        highlightStatus(status);
        Toast.makeText(this, "Статус обновлён", Toast.LENGTH_SHORT).show();
    }

    private void highlightStatus(String status) {
        btnStatusFresh.setAlpha(0.4f);
        btnStatusWorn.setAlpha(0.4f);
        btnStatusDirty.setAlpha(0.4f);

        if (Constants.STATUS_FRESH.equals(status))         btnStatusFresh.setAlpha(1f);
        else if (Constants.STATUS_SLIGHTLY_WORN.equals(status)) btnStatusWorn.setAlpha(1f);
        else if (Constants.STATUS_DIRTY.equals(status))    btnStatusDirty.setAlpha(1f);
        else btnStatusFresh.setAlpha(1f); // default
    }

    @Override public boolean onSupportNavigateUp() { finish(); return true; }
}
