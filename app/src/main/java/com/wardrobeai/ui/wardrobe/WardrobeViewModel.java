package com.wardrobeai.ui.wardrobe;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.wardrobeai.WardrobeApp;
import com.wardrobeai.data.local.dao.ClothingItemDao;
import com.wardrobeai.data.local.entity.ClothingItem;
import com.wardrobeai.data.repository.ClothingRepository;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WardrobeViewModel extends AndroidViewModel {

    private final ClothingRepository repo;
    private final ClothingItemDao itemDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // фильтр по категории
    private final MutableLiveData<String> categoryFilter = new MutableLiveData<>(null);
    private final LiveData<List<ClothingItem>> items;

    // состояние мультиселекта
    private final MutableLiveData<Boolean> selectionMode = new MutableLiveData<>(false);
    private final MutableLiveData<Set<Long>> selectedIds = new MutableLiveData<>(new HashSet<>());

    public WardrobeViewModel(@NonNull Application application) {
        super(application);
        WardrobeApp app = (WardrobeApp) application;
        repo = app.getClothingRepository();
        itemDao = app.getDatabase().clothingItemDao();

        items = Transformations.switchMap(categoryFilter, category -> {
            if (category == null || category.isEmpty()) return repo.getAllItems();
            return repo.getItemsByCategory(category);
        });
    }

    // геттеры

    public LiveData<List<ClothingItem>> getItems() { return items; }
    public LiveData<Integer> getItemCount() { return repo.getItemCount(); }
    public LiveData<Boolean> getSelectionMode() { return selectionMode; }
    public LiveData<Set<Long>> getSelectedIds() { return selectedIds; }

    // фильтр

    public void setCategory(String category) { categoryFilter.setValue(category); }

    // мультиселект

    public void enterSelectionMode(long firstItemId) {
        Set<Long> ids = new HashSet<>();
        ids.add(firstItemId);
        selectedIds.setValue(ids);
        selectionMode.setValue(true);
    }

    public void toggleSelection(long itemId) {
        Set<Long> current = new HashSet<>(getSelectedIds().getValue() != null
                ? getSelectedIds().getValue() : new HashSet<>());
        if (current.contains(itemId)) current.remove(itemId);
        else current.add(itemId);
        selectedIds.setValue(current);
    }

    public void exitSelectionMode() {
        selectedIds.setValue(new HashSet<>());
        selectionMode.setValue(false);
    }

    public int getSelectedCount() {
        Set<Long> ids = selectedIds.getValue();
        return ids != null ? ids.size() : 0;
    }

    public void updateStatusForSelected(String status, Runnable onDone) {
        Set<Long> ids = selectedIds.getValue();
        if (ids == null || ids.isEmpty()) return;
        executor.execute(() -> {
            itemDao.updateStatusBatch(status, new ArrayList<>(ids));
            if (onDone != null) onDone.run();
        });
        exitSelectionMode();
    }
}
