package com.nt118.petcare.diagnosis;

import com.nt118.petcare.diagnosis.DiagnosisResult.Prediction;
import com.nt118.petcare.diagnosis.DiagnosisResult.Urgency;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * ★2 – Bộ phân loại Bernoulli Naive Bayes tự cài đặt (không dùng thư viện học máy, không gọi API).
 *
 * Bài toán: biết thú cưng có những triệu chứng nào, tính xác suất của từng bệnh.
 *
 * Định lý Bayes:      P(bệnh | triệu chứng) ∝ P(bệnh) · P(triệu chứng | bệnh)
 * Giả định "naive":   các triệu chứng độc lập với nhau khi đã biết bệnh, nên
 *                     P(triệu chứng | bệnh) = tích P(từng triệu chứng | bệnh).
 * Mô hình Bernoulli:  mỗi triệu chứng là biến có/không. Triệu chứng KHÔNG có cũng là bằng chứng:
 *                     chó không nôn thì khả năng Parvo giảm đi.
 *
 *   score(d) = log P(d) + Σ_s [ x_s · log p_sd + (1 − x_s) · log(1 − p_sd) ]
 *
 * với x_s = 1 nếu người dùng chọn triệu chứng s, p_sd = P(s | d).
 *
 * Hai kỹ thuật số học:
 *  - Cộng log thay vì nhân xác suất: nhân hơn 30 số nhỏ hơn 1 sẽ tràn dưới về 0.
 *  - Làm mịn Laplace: p_sd = (n_sd + α) / (N_d + 2α). Nếu không, một triệu chứng chưa từng
 *    ghi nhận ở bệnh d cho p = 0, log(0) = −∞ và loại hẳn bệnh đó dù mọi triệu chứng khác đều khớp.
 *
 * Độ phức tạp: O(D · S) cho mỗi lần chẩn đoán (D bệnh, S triệu chứng).
 */
public class NaiveBayesClassifier {
    /** Hệ số làm mịn Laplace (α = 1: cộng thêm 1 ca "có" và 1 ca "không" cho mỗi triệu chứng) */
    public static final double ALPHA = 1.0;

    private final SymptomDataset dataset;

    public NaiveBayesClassifier(SymptomDataset dataset) {
        this.dataset = dataset;
    }

    /**
     * P(triệu chứng | bệnh) đã làm mịn Laplace.
     * Mẫu số cộng 2α vì biến Bernoulli có 2 giá trị (có / không). Kết quả luôn nằm trong (0, 1).
     */
    public double likelihood(SymptomDataset.Disease d, String symptomId) {
        return (d.count(symptomId) + ALPHA) / (d.cases + 2 * ALPHA);
    }

    /**
     * Tính xác suất của mọi bệnh mà loài này có thể mắc, sắp xếp giảm dần.
     *
     * @param species  "dog" hoặc "cat"
     * @param selected id các triệu chứng người dùng đã chọn
     */
    public List<Prediction> predict(String species, Set<String> chosen) {
        Set<String> selected = expand(chosen);

        // 1. Chỉ xét bệnh mà loài này mắc được (vd. mèo không mắc Parvo của chó)
        List<SymptomDataset.Disease> candidates = new ArrayList<>();
        int totalWeight = 0;
        for (SymptomDataset.Disease d : dataset.diseases) {
            int w = d.priorWeight(species);
            if (w > 0) {
                candidates.add(d);
                totalWeight += w;
            }
        }
        if (candidates.isEmpty()) return Collections.emptyList();

        // 2. Điểm log của từng bệnh
        double[] scores = new double[candidates.size()];
        for (int i = 0; i < scores.length; i++) {
            SymptomDataset.Disease d = candidates.get(i);
            double score = Math.log((double) d.priorWeight(species) / totalWeight); // log P(d)
            for (SymptomDataset.Symptom s : dataset.symptoms) {
                double p = likelihood(d, s.id);
                score += selected.contains(s.id) ? Math.log(p) : Math.log(1 - p);
            }
            scores[i] = score;
        }

        // 3. Chuẩn hóa thành xác suất có tổng bằng 1
        double[] probs = softmax(scores);

        List<Prediction> out = new ArrayList<>();
        for (int i = 0; i < scores.length; i++) {
            out.add(new Prediction(candidates.get(i), scores[i], probs[i]));
        }
        out.sort((a, b) -> Double.compare(b.probability, a.probability));
        return out;
    }

    /**
     * Bổ sung các triệu chứng được kéo theo: chọn "tiêu chảy ra máu" thì tính luôn là có "tiêu chảy".
     *
     * Vì sao cần: mô hình Bernoulli coi triệu chứng KHÔNG chọn là bằng chứng chống lại bệnh.
     * Người dùng chọn "tiêu chảy ra máu" thường không chọn thêm "tiêu chảy"; nếu không bổ sung,
     * mô hình sẽ hiểu là "không tiêu chảy" và trừ điểm oan các bệnh đường ruột.
     */
    Set<String> expand(Set<String> chosen) {
        Set<String> out = new HashSet<>(chosen);
        for (SymptomDataset.Symptom s : dataset.symptoms) {
            if (s.implies != null && chosen.contains(s.id)) out.addAll(s.implies);
        }
        return out;
    }

    /**
     * Đổi điểm log thành xác suất: p_i = e^(s_i) / Σ_j e^(s_j).
     *
     * Điểm log thường rất âm (vd. −60) nên tính e^s trực tiếp sẽ ra 0 và chia 0/0.
     * Mẹo log-sum-exp: trừ điểm lớn nhất m trước khi lấy mũ. Kết quả không đổi vì e^(−m)
     * rút gọn ở cả tử và mẫu, còn số hạng lớn nhất trở thành e^0 = 1 nên mẫu luôn ≥ 1.
     */
    static double[] softmax(double[] logScores) {
        double max = Double.NEGATIVE_INFINITY;
        for (double s : logScores) max = Math.max(max, s);

        double sum = 0;
        double[] out = new double[logScores.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = Math.exp(logScores[i] - max);
            sum += out[i];
        }
        for (int i = 0; i < out.length; i++) out[i] /= sum;
        return out;
    }

    /**
     * Chẩn đoán đầy đủ: top-K bệnh + mức khẩn cấp.
     *
     * Mức khẩn cấp = mức của bệnh đứng đầu; riêng khi có triệu chứng cờ đỏ (co giật, khó thở,
     * tiêu chảy ra máu...) thì luôn là Cấp cứu. Lý do: mô hình có thể đoán sai bệnh, nhưng những
     * triệu chứng này nguy hiểm với bất kỳ bệnh nào, nên không để xác suất quyết định.
     */
    public DiagnosisResult diagnose(String species, Set<String> selected, int topK) {
        List<Prediction> all = predict(species, selected);
        List<Prediction> top = new ArrayList<>(all.subList(0, Math.min(topK, all.size())));

        List<String> redFlags = new ArrayList<>();
        for (SymptomDataset.Symptom s : dataset.symptoms) {
            if (s.redFlag && selected.contains(s.id)) redFlags.add(s.name);
        }

        int level = top.isEmpty() ? 1 : top.get(0).disease.urgency;
        if (!redFlags.isEmpty()) level = 3;
        return new DiagnosisResult(top, Urgency.of(level), redFlags);
    }
}
