package com.wardrobeai.data.repository;

import androidx.lifecycle.LiveData;

import com.wardrobeai.data.local.dao.ClothingItemDao;
import com.wardrobeai.data.local.dao.TagDao;
import com.wardrobeai.data.local.entity.ClothingItem;
import com.wardrobeai.data.local.entity.ClothingItemWithTags;
import com.wardrobeai.data.local.entity.Tag;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ClothingRepository {

    private final ClothingItemDao itemDao;
    private final TagDao tagDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public ClothingRepository(ClothingItemDao itemDao, TagDao tagDao) {
        this.itemDao = itemDao;
        this.tagDao = tagDao;
    }

    public LiveData<List<ClothingItem>> getAllItems() {
        return itemDao.getAll();
    }

    public LiveData<List<ClothingItem>> getItemsByCategory(String category) {
        return itemDao.getByCategory(category);
    }

    public LiveData<ClothingItem> getItemById(long id) {
        return itemDao.getById(id);
    }

    public LiveData<List<Tag>> getTagsForItem(long itemId) {
        return tagDao.getTagsForItem(itemId);
    }

    public LiveData<List<String>> getAllTagNames() {
        return tagDao.getAllTagNames();
    }

    public LiveData<Integer> getItemCount() {
        return itemDao.getItemCount();
    }

    public void insertItem(ClothingItem item, List<Tag> tags, Callback<Long> callback) {
        executor.execute(() -> {
            item.createdAt = System.currentTimeMillis();
            long id = itemDao.insert(item);
            if (tags != null) {
                for (Tag tag : tags) {
                    tag.itemId = id;
                }
                tagDao.insertAll(tags);
            }
            if (callback != null) callback.onResult(id);
        });
    }

    public void updateItem(ClothingItem item, Runnable onDone) {
        executor.execute(() -> {
            itemDao.update(item);
            if (onDone != null) onDone.run();
        });
    }

    public void deleteItem(ClothingItem item, Runnable onDone) {
        executor.execute(() -> {
            itemDao.delete(item);
            if (onDone != null) onDone.run();
        });
    }

    public void addTag(Tag tag, Callback<Long> callback) {
        executor.execute(() -> {
            long id = tagDao.insert(tag);
            if (callback != null) callback.onResult(id);
        });
    }

    public void deleteTag(Tag tag, Runnable onDone) {
        executor.execute(() -> {
            tagDao.delete(tag);
            if (onDone != null) onDone.run();
        });
    }

    public void replaceMLTags(long itemId, List<Tag> newTags, Runnable onDone) {
        executor.execute(() -> {
            tagDao.deleteByItemAndSource(itemId, "ML_KIT");
            for (Tag tag : newTags) {
                tag.itemId = itemId;
                tag.source = "ML_KIT";
            }
            tagDao.insertAll(newTags);
            if (onDone != null) onDone.run();
        });
    }

    public interface Callback<T> {
        void onResult(T result);
    }
}
