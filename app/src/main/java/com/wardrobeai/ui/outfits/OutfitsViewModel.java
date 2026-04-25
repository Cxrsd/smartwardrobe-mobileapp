package com.wardrobeai.ui.outfits;

import android.app.Application;
import android.util.Pair;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.wardrobeai.WardrobeApp;
import com.wardrobeai.data.local.dao.OutfitDao;
import com.wardrobeai.data.local.entity.Outfit;
import com.wardrobeai.data.local.entity.OutfitItem;
import com.wardrobeai.data.repository.OutfitRepository;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OutfitsViewModel extends AndroidViewModel {

    private final OutfitRepository repo;
    private final OutfitDao outfitDao;
    private final LiveData<List<Outfit>> outfits;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // пара (outfitId, items) - фрагмент маршрутизирует в кэш адаптера по outfitId
    private final MutableLiveData<Pair<Long, List<OutfitDao.OutfitItemDetail>>>
            outfitItemsLoaded = new MutableLiveData<>();

    public OutfitsViewModel(@NonNull Application application) {
        super(application);
        WardrobeApp app = (WardrobeApp) application;
        repo      = app.getOutfitRepository();
        outfitDao = app.getDatabase().outfitDao();
        outfits   = repo.getAllOutfits();
    }

    public LiveData<List<Outfit>> getOutfits() { return outfits; }

    public LiveData<List<OutfitItem>> getOutfitItems(long outfitId) {
        return repo.getOutfitItems(outfitId);
    }

    public void loadOutfitItems(long outfitId) {
        executor.execute(() -> {
            List<OutfitDao.OutfitItemDetail> details = outfitDao.getOutfitItemDetails(outfitId);
            outfitItemsLoaded.postValue(Pair.create(outfitId, details));
        });
    }

    public LiveData<Pair<Long, List<OutfitDao.OutfitItemDetail>>> getOutfitItemsLoaded() {
        return outfitItemsLoaded;
    }

    public void toggleFavorite(Outfit outfit) { repo.toggleFavorite(outfit, null); }
    public void deleteOutfit(Outfit outfit)   { repo.deleteOutfit(outfit, null); }
}
