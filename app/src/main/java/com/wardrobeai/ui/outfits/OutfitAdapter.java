package com.wardrobeai.ui.outfits;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.wardrobeai.R;
import com.wardrobeai.data.local.dao.OutfitDao;
import com.wardrobeai.data.local.entity.Outfit;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OutfitAdapter extends ListAdapter<Outfit, OutfitAdapter.ViewHolder> {

    public interface OnFavoriteClick { void onFavorite(Outfit outfit); }
    public interface OnDeleteClick   { void onDelete(Outfit outfit); }
    public interface OnOutfitClick   { void onClick(Outfit outfit); }

    private final OnFavoriteClick favListener;
    private final OnDeleteClick   delListener;
    private final OnOutfitClick   clickListener;

    // кэш миниатюр: outfitId -> список вещей; заполняется асинхронно
    private final Map<Long, List<OutfitDao.OutfitItemDetail>> itemsCache = new HashMap<>();

    private static final DiffUtil.ItemCallback<Outfit> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Outfit>() {
                @Override public boolean areItemsTheSame(@NonNull Outfit a, @NonNull Outfit b) {
                    return a.id == b.id;
                }
                @Override public boolean areContentsTheSame(@NonNull Outfit a, @NonNull Outfit b) {
                    return a.id == b.id && a.isFavorite == b.isFavorite && a.name.equals(b.name);
                }
            };

    public OutfitAdapter(OnFavoriteClick favListener,
                         OnDeleteClick delListener,
                         OnOutfitClick clickListener) {
        super(DIFF_CALLBACK);
        this.favListener   = favListener;
        this.delListener   = delListener;
        this.clickListener = clickListener;
    }

    public void setOutfitItems(long outfitId, List<OutfitDao.OutfitItemDetail> details) {
        itemsCache.put(outfitId, details);
        // обновляем только карточку, чьи данные пришли, не весь список
        List<Outfit> current = getCurrentList();
        for (int i = 0; i < current.size(); i++) {
            if (current.get(i).id == outfitId) {
                notifyItemChanged(i);
                break;
            }
        }
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_outfit, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Outfit outfit = getItem(position);
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

        h.tvName.setText(outfit.name != null && !outfit.name.isEmpty()
                ? outfit.name : "Образ");
        h.tvDate.setText(sdf.format(new Date(outfit.createdAt)));
        h.tvWeather.setText(String.format(Locale.getDefault(),
                "%.0f°C, %s", outfit.weatherTemp, outfit.weatherCondition));
        h.tvContext.setText(contextLabel(outfit.context));
        h.btnFav.setImageResource(
                outfit.isFavorite ? R.drawable.ic_favorite_filled : R.drawable.ic_favorite_outline);

        h.btnFav.setOnClickListener(v -> favListener.onFavorite(outfit));
        h.btnDelete.setOnClickListener(v -> delListener.onDelete(outfit));
        h.itemView.setOnClickListener(v -> clickListener.onClick(outfit));

        // заполняем миниатюры, если данные уже загружены
        List<OutfitDao.OutfitItemDetail> details = itemsCache.get(outfit.id);
        populateThumbnails(h.llItems, details, h.itemView.getContext());
    }

    private void populateThumbnails(LinearLayout container,
                                    List<OutfitDao.OutfitItemDetail> details,
                                    Context ctx) {
        container.removeAllViews();
        if (details == null || details.isEmpty()) return;

        int sizePx = (int) (80 * ctx.getResources().getDisplayMetrics().density);
        int marginPx = (int) (6 * ctx.getResources().getDisplayMetrics().density);

        for (OutfitDao.OutfitItemDetail d : details) {
            LinearLayout cell = new LinearLayout(ctx);
            cell.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams cellParams =
                    new LinearLayout.LayoutParams(sizePx, ViewGroup.LayoutParams.WRAP_CONTENT);
            cellParams.setMarginEnd(marginPx);
            cell.setLayoutParams(cellParams);

            ImageView iv = new ImageView(ctx);
            iv.setLayoutParams(new LinearLayout.LayoutParams(sizePx, sizePx));
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            if (d.imagePath != null) {
                Glide.with(ctx).load(d.imagePath).centerCrop().into(iv);
            }

            TextView tvSlot = new TextView(ctx);
            tvSlot.setTextSize(10f);
            tvSlot.setText(slotLabel(d.slot));
            tvSlot.setMaxLines(1);

            cell.addView(iv);
            cell.addView(tvSlot);
            container.addView(cell);
        }
    }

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

    private static String contextLabel(String ctx) {
        if (ctx == null) return "";
        switch (ctx) {
            case "casual": return "На каждый день";
            case "work":   return "На работу";
            case "sport":  return "Спорт";
            case "date":   return "Свидание";
            case "walk":   return "Прогулка";
            case "party":  return "Вечеринка";
            default:       return ctx;
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvDate, tvWeather, tvContext;
        ImageButton btnFav, btnDelete;
        LinearLayout llItems;

        ViewHolder(View v) {
            super(v);
            tvName    = v.findViewById(R.id.tv_outfit_name);
            tvDate    = v.findViewById(R.id.tv_outfit_date);
            tvWeather = v.findViewById(R.id.tv_outfit_weather);
            tvContext = v.findViewById(R.id.tv_outfit_context);
            btnFav    = v.findViewById(R.id.btn_outfit_fav);
            btnDelete = v.findViewById(R.id.btn_outfit_delete);
            llItems   = v.findViewById(R.id.ll_outfit_items);
        }
    }
}
