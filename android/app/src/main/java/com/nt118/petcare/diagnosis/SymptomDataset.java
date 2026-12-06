package com.nt118.petcare.diagnosis;

import com.google.gson.Gson;

import java.io.Reader;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Dữ liệu huấn luyện cho bộ chẩn đoán (★2), đọc từ assets/symptom_dataset.json.
 *
 * Mỗi bệnh có {@code cases} ca tham chiếu; với mỗi triệu chứng, dữ liệu ghi SỐ CA có triệu chứng đó.
 * Lưu dạng số đếm (không lưu sẵn xác suất) để {@link NaiveBayesClassifier} tự tính xác suất
 * và làm mịn Laplace.
 *
 * Lớp này không dùng API Android nào nên chạy được trong unit test trên máy tính.
 */
public class SymptomDataset {
    public int version;
    public List<Symptom> symptoms;
    public List<Disease> diseases;

    public static class Symptom {
        public String id;
        public String name;
        public String group;
        /** Triệu chứng "cờ đỏ": chỉ cần có là xếp mức Cấp cứu, bất kể bệnh nào đứng đầu */
        public boolean redFlag;
        /** Triệu chứng này kéo theo triệu chứng khác, vd. "tiêu chảy ra máu" thì chắc chắn có "tiêu chảy" */
        public List<String> implies;
    }

    public static class Disease {
        public String id;
        public String name;
        public String advice;
        /** 1 = theo dõi tại nhà, 2 = nên đi khám, 3 = cấp cứu */
        public int urgency;
        /** Tổng số ca tham chiếu của bệnh này */
        public int cases;
        /** Trọng số mức độ phổ biến theo loài ("dog", "cat"). Không ghi = loài đó không mắc. */
        public Map<String, Integer> prior;
        /** id triệu chứng → số ca (trên {@code cases}) có triệu chứng đó */
        public Map<String, Integer> symptoms;

        /** Trọng số phổ biến của bệnh ở một loài; 0 nếu loài đó không mắc */
        public int priorWeight(String species) {
            Integer w = prior == null ? null : prior.get(species);
            return w == null ? 0 : w;
        }

        /** Số ca có triệu chứng này; 0 nếu bệnh không ghi nhận triệu chứng đó */
        public int count(String symptomId) {
            Integer n = symptoms == null ? null : symptoms.get(symptomId);
            return n == null ? 0 : n;
        }
    }

    /** Đọc JSON và kiểm tra tính hợp lệ. Ném IllegalStateException nếu dữ liệu sai. */
    public static SymptomDataset parse(Reader reader) {
        SymptomDataset ds = new Gson().fromJson(reader, SymptomDataset.class);
        if (ds == null) throw new IllegalStateException("File dữ liệu triệu chứng rỗng");
        ds.validate();
        return ds;
    }

    /**
     * Dữ liệu sai thì kết quả chẩn đoán sai mà không ai biết, nên kiểm tra ngay khi nạp:
     * id không trùng, bệnh chỉ tham chiếu triệu chứng có thật, số đếm nằm trong [0, cases].
     */
    void validate() {
        if (symptoms == null || symptoms.isEmpty()) throw new IllegalStateException("Thiếu danh sách triệu chứng");
        if (diseases == null || diseases.isEmpty()) throw new IllegalStateException("Thiếu danh sách bệnh");

        Set<String> symptomIds = new HashSet<>();
        for (Symptom s : symptoms) {
            if (s.id == null || s.name == null) throw new IllegalStateException("Triệu chứng thiếu id hoặc tên");
            if (!symptomIds.add(s.id)) throw new IllegalStateException("Trùng id triệu chứng: " + s.id);
        }

        for (Symptom s : symptoms) {
            if (s.implies == null) continue;
            for (String other : s.implies) {
                if (!symptomIds.contains(other)) {
                    throw new IllegalStateException(s.id + ": implies triệu chứng không tồn tại: " + other);
                }
            }
        }

        Set<String> diseaseIds = new HashSet<>();
        for (Disease d : diseases) {
            if (d.id == null || d.name == null) throw new IllegalStateException("Bệnh thiếu id hoặc tên");
            if (!diseaseIds.add(d.id)) throw new IllegalStateException("Trùng id bệnh: " + d.id);
            if (d.cases <= 0) throw new IllegalStateException(d.id + ": cases phải > 0");
            if (d.urgency < 1 || d.urgency > 3) throw new IllegalStateException(d.id + ": urgency phải từ 1 đến 3");
            if (d.symptoms == null || d.symptoms.isEmpty()) throw new IllegalStateException(d.id + ": thiếu triệu chứng");
            for (Map.Entry<String, Integer> e : d.symptoms.entrySet()) {
                if (!symptomIds.contains(e.getKey())) {
                    throw new IllegalStateException(d.id + ": triệu chứng không tồn tại: " + e.getKey());
                }
                if (e.getValue() == null || e.getValue() < 0 || e.getValue() > d.cases) {
                    throw new IllegalStateException(d.id + ": số ca của " + e.getKey() + " phải trong [0, " + d.cases + "]");
                }
            }
        }
    }

    public Symptom findSymptom(String id) {
        for (Symptom s : symptoms) if (s.id.equals(id)) return s;
        return null;
    }
}
