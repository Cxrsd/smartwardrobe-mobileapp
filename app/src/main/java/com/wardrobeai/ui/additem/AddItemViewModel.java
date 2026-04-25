package com.wardrobeai.ui.additem;

import android.app.Application;
import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.wardrobeai.WardrobeApp;
import com.wardrobeai.data.local.entity.ClothingItem;
import com.wardrobeai.data.local.entity.Tag;
import com.wardrobeai.data.repository.ClothingRepository;
import com.wardrobeai.ml.ClothingClassification;
import com.wardrobeai.ml.ImageClassifier;
import com.wardrobeai.util.Constants;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddItemViewModel extends AndroidViewModel {

    private final ClothingRepository repo;
    private final ImageClassifier classifier;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<ClothingClassification> classification = new MutableLiveData<>();
    private final MutableLiveData<String>      imagePath   = new MutableLiveData<>();
    private final MutableLiveData<Boolean>     saving      = new MutableLiveData<>(false);
    private final MutableLiveData<Long>        savedItemId = new MutableLiveData<>();
    private final MutableLiveData<String>      error       = new MutableLiveData<>();
    private long                               editItemId  = -1;
    private final MutableLiveData<ClothingItem> editItem   = new MutableLiveData<>();
    private final MutableLiveData<Boolean>     itemUpdated = new MutableLiveData<>();

    public AddItemViewModel(@NonNull Application application) {
        super(application);
        repo       = ((WardrobeApp) application).getClothingRepository();
        classifier = new ImageClassifier();
    }

    public LiveData<ClothingClassification> getClassification() { return classification; }
    public LiveData<String>      getImagePath()   { return imagePath;   }
    public LiveData<Boolean>     getSaving()      { return saving;      }
    public LiveData<Long>        getSavedItemId() { return savedItemId; }
    public LiveData<String>      getError()       { return error;       }
    public LiveData<ClothingItem> getEditItem()   { return editItem;    }
    public LiveData<Boolean>     getItemUpdated() { return itemUpdated; }
    public boolean isEditMode()                   { return editItemId > 0; }

    public void initEditMode(long itemId) {
        this.editItemId = itemId;
        executor.execute(() -> {
            ClothingItem item = ((WardrobeApp) getApplication())
                    .getDatabase().clothingItemDao().getByIdSync(itemId);
            editItem.postValue(item);
            if (item != null) imagePath.postValue(item.imagePath);
        });
    }

    public void setImagePath(String path) { imagePath.setValue(path); }

    public void classifyImage(Bitmap bitmap) {
        classifier.classify(bitmap, new ImageClassifier.OnClassificationResult() {
            @Override public void onResult(ClothingClassification result) { classification.postValue(result); }
            @Override public void onError(Exception e) { error.postValue("Ошибка ML Kit: " + e.getMessage()); }
        });
    }

    public void saveItem(String name, String category, String subcategory,
                         String color, String style, int tempMin, int tempMax,
                         String seasons, List<String> userTags) {
        String path = imagePath.getValue();
        if (path == null) { error.setValue("Сначала выберите фото"); return; }

        saving.setValue(true);

        ClothingItem item = new ClothingItem();
        item.imagePath   = path;
        item.name        = name;
        item.category    = category;
        item.subcategory = subcategory;
        item.color       = color;
        item.style       = style;
        item.tempMin     = tempMin;
        item.tempMax     = tempMax;
        item.seasons     = seasons;
        item.createdAt   = System.currentTimeMillis();

        List<Tag> tags = new ArrayList<>();
        ClothingClassification cls = classification.getValue();
        if (cls != null && cls.tags != null) {
            for (String t : cls.tags) { Tag tag = new Tag(); tag.name = t; tag.source = Constants.TAG_SOURCE_ML;   tags.add(tag); }
        }
        if (userTags != null) {
            for (String t : userTags)  { Tag tag = new Tag(); tag.name = t; tag.source = Constants.TAG_SOURCE_USER; tags.add(tag); }
        }

        repo.insertItem(item, tags, id -> { saving.postValue(false); savedItemId.postValue(id); });
    }

    // обновляет только метаданные - фото, теги и статистика ношения не трогаются
    public void updateItem(String name, String category, String subcategory,
                           String color, String style, int tempMin, int tempMax, String seasons) {
        ClothingItem item = editItem.getValue();
        if (item == null) { error.setValue("Ошибка: вещь не загружена"); return; }

        saving.setValue(true);
        item.name        = name;
        item.category    = category;
        item.subcategory = subcategory;
        item.color       = color;
        item.style       = style;
        item.tempMin     = tempMin;
        item.tempMax     = tempMax;
        item.seasons     = seasons;

        repo.updateItem(item, () -> { saving.postValue(false); itemUpdated.postValue(true); });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        classifier.close();
    }
}
