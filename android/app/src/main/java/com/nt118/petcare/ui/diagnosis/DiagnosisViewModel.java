package com.nt118.petcare.ui.diagnosis;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.nt118.petcare.data.repository.Resource;
import com.nt118.petcare.diagnosis.DiagnosisResult;
import com.nt118.petcare.diagnosis.NaiveBayesClassifier;
import com.nt118.petcare.diagnosis.SymptomDataset;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Trạng thái màn chẩn đoán (★2): loài, các triệu chứng đã chọn, kết quả. Giữ nguyên khi xoay màn hình.
 *
 * Đọc file dữ liệu và chạy thuật toán trên luồng nền (ExecutorService), không chạy trên luồng
 * giao diện. Kết quả trả về bằng LiveData.postValue() vì luồng nền không được sửa giao diện trực tiếp.
 */
public class DiagnosisViewModel extends AndroidViewModel {
    public static final int TOP_K = 3;
    private static final String DATASET_FILE = "symptom_dataset.json";

    public final MutableLiveData<Resource<SymptomDataset>> dataset = new MutableLiveData<>();
    /** null = chưa chẩn đoán, hoặc lựa chọn đã thay đổi nên kết quả cũ không còn đúng */
    public final MutableLiveData<DiagnosisResult> result = new MutableLiveData<>();

    public String species = "dog";
    public final Set<String> selected = new LinkedHashSet<>();

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    /** Gán trên luồng nền, đọc trên luồng giao diện → volatile */
    private volatile NaiveBayesClassifier classifier;

    public DiagnosisViewModel(@NonNull Application app) {
        super(app);
        loadDataset();
    }

    private void loadDataset() {
        dataset.setValue(Resource.loading());
        executor.execute(() -> {
            try (Reader r = new InputStreamReader(
                    getApplication().getAssets().open(DATASET_FILE), StandardCharsets.UTF_8)) {
                SymptomDataset ds = SymptomDataset.parse(r);
                classifier = new NaiveBayesClassifier(ds);
                dataset.postValue(Resource.success(ds));
            } catch (IOException | RuntimeException e) {
                dataset.postValue(Resource.error("Không đọc được dữ liệu triệu chứng: " + e.getMessage(), 0));
            }
        });
    }

    public void diagnose() {
        NaiveBayesClassifier nb = classifier;
        if (nb == null || selected.isEmpty()) return;
        // Chụp lại lựa chọn hiện tại: luồng nền không đọc Set mà luồng giao diện còn có thể sửa
        Set<String> snapshot = new HashSet<>(selected);
        String sp = species;
        executor.execute(() -> result.postValue(nb.diagnose(sp, snapshot, TOP_K)));
    }

    /** Gọi khi người dùng đổi loài hoặc triệu chứng: kết quả đang hiện không còn khớp */
    public void clearResult() {
        if (result.getValue() != null) result.setValue(null);
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
    }
}
