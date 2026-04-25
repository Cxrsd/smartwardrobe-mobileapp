package com.wardrobeai.ui.wardrobe;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.wardrobeai.R;
import com.wardrobeai.data.local.entity.ClothingItem;

import java.util.Set;

public class ClothingAdapter extends ListAdapter<ClothingItem, ClothingAdapter.ViewHolder> {

    public interface OnItemClick  { void onClick(ClothingItem item); }
    public interface OnItemLongClick { void onLongClick(ClothingItem item); }

    private final OnItemClick clickListener;
    private final OnItemLongClick longClickListener;
    private Set<Long> selectedIds = null;

    public ClothingAdapter(OnItemClick click, OnItemLongClick longClick) {
        super(DIFF);
        this.clickListener = click;
        this.longClickListener = longClick;
    }

    private static final DiffUtil.ItemCallback<ClothingItem> DIFF =
            new DiffUtil.ItemCallback<ClothingItem>() {
                @Override public boolean areItemsTheSame(@NonNull ClothingItem a, @NonNull ClothingItem b) {
                    return a.id == b.id;
                }
                @Override public boolean areContentsTheSame(@NonNull ClothingItem a, @NonNull ClothingItem b) {
                    return a.id == b.id
                            && a.timesSelected == b.timesSelected
                            && a.status != null && a.status.equals(b.status)
                            && (a.name != null ? a.name.equals(b.name) : b.name == null);
                }
            };

    public void setSelectionMode(Set<Long> selectedIds) {
        this.selectedIds = selectedIds;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_clothing, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ClothingItem item = getItem(position);
        h.tvName.setText(item.name);
        h.tvCategory.setText(item.category);
        h.tvWornCount.setText("×" + item.timesSelected);

        // индикатор статуса
        h.tvStatus.setText(statusLabel(item.status));
        h.tvStatus.setBackgroundResource(statusBg(item.status));

        // фото
        if (item.imagePath != null) {
            Glide.with(h.ivPhoto).load(item.imagePath).centerCrop()
                    .placeholder(R.drawable.ic_placeholder).into(h.ivPhoto);
        } else {
            h.ivPhoto.setImageResource(R.drawable.ic_placeholder);
        }

        // оверлей выделения
        boolean inSelectionMode = selectedIds != null;
        boolean isSelected = inSelectionMode && selectedIds.contains(item.id);
        h.selectionOverlay.setVisibility(isSelected ? View.VISIBLE : View.GONE);
        h.itemView.setAlpha(inSelectionMode && !isSelected ? 0.6f : 1f);

        h.itemView.setOnClickListener(v -> {
            if (selectedIds != null) toggleSelection(item);
            else clickListener.onClick(item);
        });

        h.itemView.setOnLongClickListener(v -> {
            longClickListener.onLongClick(item);
            return true;
        });
    }

    private void toggleSelection(ClothingItem item) {
        if (selectedIds == null) return;
        if (selectedIds.contains(item.id)) selectedIds.remove(item.id);
        else selectedIds.add(item.id);
        notifyDataSetChanged(); // пока маленький список -> допустимо; для больших лучше notifyItemChanged
    }

    private static String statusLabel(String status) {
        if (status == null) return "Свежая";
        switch (status) {
            case "SLIGHTLY_WORN": return "Ношеная";
            case "DIRTY":         return "Грязная";
            default:              return "Свежая";
        }
    }

    private static int statusBg(String status) {
        if (status == null) return R.drawable.bg_status_fresh;
        switch (status) {
            case "SLIGHTLY_WORN": return R.drawable.bg_status_worn;
            case "DIRTY":         return R.drawable.bg_status_dirty;
            default:              return R.drawable.bg_status_fresh;
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPhoto;
        View selectionOverlay;
        TextView tvName, tvCategory, tvWornCount, tvStatus;

        ViewHolder(View v) {
            super(v);
            ivPhoto          = v.findViewById(R.id.iv_item_photo);
            tvName           = v.findViewById(R.id.tv_item_name);
            tvCategory       = v.findViewById(R.id.tv_item_category);
            tvWornCount      = v.findViewById(R.id.tv_item_worn_count);
            tvStatus         = v.findViewById(R.id.tv_item_status);
            selectionOverlay = v.findViewById(R.id.selection_overlay);
        }
    }
}
