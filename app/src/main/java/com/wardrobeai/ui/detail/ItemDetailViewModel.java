package com.wardrobeai.ui.detail;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.wardrobeai.WardrobeApp;
import com.wardrobeai.data.local.dao.ClothingItemDao;
import com.wardrobeai.data.local.dao.WearHistoryDao;
import com.wardrobeai.data.local.entity.ClothingItem;
import com.wardrobeai.data.local.entity.ContextCount;
import com.wardrobeai.data.local.entity.Tag;
import com.wardrobeai.data.repository.ClothingRepository;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ItemDetailViewModel extends AndroidViewModel {

    private final ClothingRepository repo;
    private final ClothingItemDao itemDao;
    private final WearHistoryDao wearHistoryDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private LiveData<ClothingItem> item;
    private LiveData<List<Tag>> tags;
    private final MutableLiveData<List<ContextCount>> contextStats = new MutableLiveData<>();
    private final MutableLiveData<Boolean> deleted = new MutableLiveData<>(false);

    public ItemDetailViewModel(@NonNull Application application) {
        super(application);
        WardrobeApp app = (WardrobeApp) application;
        repo = app.getClothingRepository();
        itemDao = app.getDatabase().clothingItemDao();
        wearHistoryDao = app.getDatabase().wearHistoryDao();
    }

    public void loadItem(long itemId) {
        item = repo.getItemById(itemId);
        tags = repo.getTagsForItem(itemId);
        executor.execute(() ->
                contextStats.postValue(wearHistoryDao.getTopContextsForItem(itemId)));
    }

    public LiveData<ClothingItem> getItem() { return item; }
    public LiveData<List<Tag>> getTags() { return tags; }
    public LiveData<List<ContextCount>> getContextStats() { return contextStats; }
    public LiveData<Boolean> getDeleted() { return deleted; }

    public void setStatus(long itemId, String status) {
        executor.execute(() -> itemDao.updateStatus(itemId, status));
    }

    public void updateItem(ClothingItem updated) { repo.updateItem(updated, null); }

    public void addUserTag(long itemId, String tagName) {
        Tag tag = new Tag();
        tag.itemId = itemId;
        tag.name = tagName;
        tag.source = "USER";
        repo.addTag(tag, null);
    }

    public void deleteTag(Tag tag) { repo.deleteTag(tag, null); }

    public void deleteItem(ClothingItem it) {
        repo.deleteItem(it, () -> deleted.postValue(true));
    }
}
