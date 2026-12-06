package com.nt118.petcare.diagnosis;

import java.util.List;

/** Kết quả chẩn đoán sơ bộ: các bệnh có khả năng nhất + mức độ khẩn cấp. */
public class DiagnosisResult {

    public enum Urgency {
        HOME(1, "Theo dõi tại nhà"),
        VISIT(2, "Nên đi khám"),
        EMERGENCY(3, "Cấp cứu");

        public final int level;
        public final String label;

        Urgency(int level, String label) {
            this.level = level;
            this.label = label;
        }

        public static Urgency of(int level) {
            return level >= 3 ? EMERGENCY : level == 2 ? VISIT : HOME;
        }
    }

    /** Một bệnh kèm xác suất hậu nghiệm P(bệnh | triệu chứng) */
    public static class Prediction {
        public final SymptomDataset.Disease disease;
        /** Điểm log chưa chuẩn hóa: log P(bệnh) + Σ log P(triệu chứng | bệnh) */
        public final double logScore;
        /** Xác suất sau khi chuẩn hóa softmax, trong [0, 1] */
        public final double probability;

        public Prediction(SymptomDataset.Disease disease, double logScore, double probability) {
            this.disease = disease;
            this.logScore = logScore;
            this.probability = probability;
        }
    }

    /** Các bệnh có xác suất cao nhất, giảm dần */
    public final List<Prediction> top;
    public final Urgency urgency;
    /** Tên các triệu chứng cờ đỏ người dùng đã chọn (rỗng nếu không có) */
    public final List<String> redFlags;

    public DiagnosisResult(List<Prediction> top, Urgency urgency, List<String> redFlags) {
        this.top = top;
        this.urgency = urgency;
        this.redFlags = redFlags;
    }
}
