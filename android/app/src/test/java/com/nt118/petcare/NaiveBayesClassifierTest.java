package com.nt118.petcare;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.nt118.petcare.diagnosis.DiagnosisResult;
import com.nt118.petcare.diagnosis.DiagnosisResult.Prediction;
import com.nt118.petcare.diagnosis.DiagnosisResult.Urgency;
import com.nt118.petcare.diagnosis.NaiveBayesClassifier;
import com.nt118.petcare.diagnosis.SymptomDataset;

import org.junit.Before;
import org.junit.Test;

import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Kiểm thử ★2: thuật toán Naive Bayes và bộ dữ liệu thật trong assets. */
public class NaiveBayesClassifierTest {
    private SymptomDataset dataset;
    private NaiveBayesClassifier nb;

    @Before
    public void setUp() throws Exception {
        // Gradle chạy unit test với thư mục làm việc là module "app"
        try (Reader r = Files.newBufferedReader(
                Paths.get("src/main/assets/symptom_dataset.json"), StandardCharsets.UTF_8)) {
            dataset = SymptomDataset.parse(r);
        }
        nb = new NaiveBayesClassifier(dataset);
    }

    private static Set<String> set(String... ids) {
        return new HashSet<>(Arrays.asList(ids));
    }

    private String topId(String species, String... symptoms) {
        return nb.predict(species, set(symptoms)).get(0).disease.id;
    }

    // ---------- Tính chất toán học ----------

    @Test
    public void probabilities_sumToOne_andSortedDescending() {
        List<Prediction> out = nb.predict("dog", set("vomiting", "diarrhea"));
        double sum = 0;
        for (int i = 0; i < out.size(); i++) {
            double p = out.get(i).probability;
            assertTrue(p >= 0 && p <= 1);
            if (i > 0) assertTrue(out.get(i - 1).probability >= p);
            sum += p;
        }
        assertEquals(1.0, sum, 1e-9);
    }

    @Test
    public void laplace_unseenSymptom_isNeverZero() {
        SymptomDataset.Disease parvo = disease("parvo");
        // Parvo không ghi nhận "ho": không làm mịn thì P = 0, có làm mịn thì (0 + 1) / (100 + 2)
        assertEquals(0, parvo.count("cough"));
        assertEquals(1.0 / 102, nb.likelihood(parvo, "cough"), 1e-12);
        // Triệu chứng đã ghi nhận: 85 ca trên 100 → (85 + 1) / (100 + 2)
        assertEquals(86.0 / 102, nb.likelihood(parvo, "vomiting"), 1e-12);
        // Mọi xác suất phải nằm hẳn trong (0, 1), nếu không log(p) hoặc log(1 − p) = −∞
        for (SymptomDataset.Disease d : dataset.diseases) {
            for (SymptomDataset.Symptom s : dataset.symptoms) {
                double p = nb.likelihood(d, s.id);
                assertTrue(p > 0 && p < 1);
            }
        }
    }

    @Test
    public void laplace_keepsDiseasePossible_whenOneSymptomDoesNotFit() {
        // Chó có đủ triệu chứng Parvo nhưng kèm "ho" (Parvo chưa từng ghi nhận ho)
        List<Prediction> out = nb.predict("dog",
                set("vomiting", "bloody_diarrhea", "diarrhea", "loss_appetite", "lethargy", "cough"));
        assertEquals("parvo", out.get(0).disease.id);
        for (Prediction p : out) {
            assertFalse(Double.isInfinite(p.logScore));
            assertFalse(Double.isNaN(p.probability));
        }
    }

    @Test
    public void softmax_isStable_withVeryNegativeScores() throws Exception {
        // e^(-1000) = 0 trong kiểu double: tính trực tiếp sẽ ra 0/0 = NaN
        double[] p = invokeSoftmax(new double[]{-1000, -1001, -1002});
        assertEquals(1.0, p[0] + p[1] + p[2], 1e-12);
        assertEquals(Math.E, p[0] / p[1], 1e-9); // chênh 1 đơn vị log = gấp e lần
        assertTrue(p[0] > p[1] && p[1] > p[2]);
    }

    @Test
    public void moreMatchingSymptoms_increaseProbability() {
        double p1 = probabilityOf("otitis", "dog", "head_shaking");
        double p2 = probabilityOf("otitis", "dog", "head_shaking", "ear_odor_discharge");
        assertTrue(p2 > p1);
    }

    @Test
    public void noSymptoms_followsPriorOrder() {
        // Không có bằng chứng nào: bệnh hiếm, nặng (nhiều triệu chứng) không được đứng đầu
        List<Prediction> out = nb.predict("dog", Collections.emptySet());
        assertEquals(1, out.get(0).disease.urgency);
    }

    @Test
    public void impliedSymptom_countsAsSelected() {
        // "Tiêu chảy ra máu" kéo theo "tiêu chảy": chọn thêm "tiêu chảy" hay không, kết quả như nhau
        double withOnlyBloody = probabilityOf("parvo", "dog", "bloody_diarrhea", "vomiting");
        double withBoth = probabilityOf("parvo", "dog", "bloody_diarrhea", "diarrhea", "vomiting");
        assertEquals(withBoth, withOnlyBloody, 1e-12);
    }

    // ---------- Lọc theo loài ----------

    @Test
    public void species_filtersDiseases() {
        for (Prediction p : nb.predict("cat", set("vomiting", "diarrhea"))) {
            assertFalse("Mèo không mắc Parvo của chó", p.disease.id.equals("parvo"));
            assertFalse(p.disease.id.equals("distemper"));
            assertFalse(p.disease.id.equals("kennel_cough"));
        }
        for (Prediction p : nb.predict("dog", set("sneezing"))) {
            assertFalse(p.disease.id.equals("feline_uri"));
            assertFalse(p.disease.id.equals("panleukopenia"));
        }
        assertTrue(nb.predict("bird", set("vomiting")).isEmpty());
    }

    // ---------- Ca bệnh có đáp án biết trước ----------

    @Test
    public void case_parvo() {
        assertEquals("parvo", topId("dog", "vomiting", "bloody_diarrhea", "loss_appetite", "lethargy"));
    }

    @Test
    public void case_distemper() {
        assertEquals("distemper", topId("dog", "fever", "eye_discharge", "nasal_discharge", "cough", "tremors"));
    }

    @Test
    public void case_kennelCough() {
        assertEquals("kennel_cough", topId("dog", "cough"));
    }

    @Test
    public void case_felineUri() {
        assertEquals("feline_uri", topId("cat", "sneezing", "nasal_discharge", "eye_discharge"));
    }

    @Test
    public void case_panleukopenia() {
        assertEquals("panleukopenia",
                topId("cat", "vomiting", "diarrhea", "loss_appetite", "lethargy", "fever", "dehydration"));
    }

    @Test
    public void case_fleas() {
        assertEquals("fleas_ticks", topId("dog", "itching", "visible_parasites"));
    }

    @Test
    public void case_ringworm() {
        assertEquals("ringworm", topId("cat", "circular_lesions", "hair_loss"));
    }

    @Test
    public void case_mange() {
        assertEquals("mange", topId("dog", "itching", "hair_loss", "red_skin"));
    }

    @Test
    public void case_otitis() {
        assertEquals("otitis", topId("dog", "head_shaking", "ear_odor_discharge"));
    }

    @Test
    public void case_worms() {
        assertEquals("worms", topId("dog", "worms_in_stool", "bloated_belly", "weight_loss"));
    }

    @Test
    public void case_urinary() {
        assertEquals("urinary", topId("cat", "straining_urinate", "blood_urine", "frequent_urination"));
    }

    @Test
    public void case_kidney() {
        assertEquals("kidney", topId("cat", "increased_thirst", "weight_loss", "frequent_urination"));
    }

    @Test
    public void case_poisoning() {
        assertEquals("poisoning", topId("dog", "vomiting", "drooling", "tremors", "seizures"));
    }

    @Test
    public void case_heatstroke() {
        assertEquals("heatstroke", topId("dog", "heavy_panting", "drooling", "collapse"));
    }

    @Test
    public void case_mildUpset() {
        assertEquals("dietary", topId("dog", "vomiting"));
    }

    // ---------- Mức khẩn cấp ----------

    @Test
    public void urgency_followsTopDisease() {
        DiagnosisResult r = nb.diagnose("dog", set("itching", "visible_parasites"), 3);
        assertEquals(Urgency.HOME, r.urgency);
        assertTrue(r.redFlags.isEmpty());
        assertEquals(3, r.top.size());

        r = nb.diagnose("dog", set("head_shaking", "ear_odor_discharge"), 3);
        assertEquals(Urgency.VISIT, r.urgency);
    }

    @Test
    public void urgency_redFlag_alwaysEmergency() {
        // Bệnh đứng đầu là ve rận (mức 1) nhưng có "khó thở" → vẫn phải báo Cấp cứu
        DiagnosisResult r = nb.diagnose("dog", set("itching", "visible_parasites", "difficulty_breathing"), 3);
        assertEquals("fleas_ticks", r.top.get(0).disease.id);
        assertEquals(Urgency.EMERGENCY, r.urgency);
        assertEquals(Collections.singletonList("Khó thở"), r.redFlags);
    }

    // ---------- Kiểm tra dữ liệu ----------

    @Test
    public void dataset_hasExpectedSize() {
        assertEquals(16, dataset.diseases.size());
        assertEquals(34, dataset.symptoms.size());
    }

    @Test
    public void dataset_rejectsUnknownSymptom() {
        String bad = "{\"symptoms\":[{\"id\":\"a\",\"name\":\"A\"}],"
                + "\"diseases\":[{\"id\":\"d\",\"name\":\"D\",\"urgency\":1,\"cases\":10,"
                + "\"prior\":{\"dog\":1},\"symptoms\":{\"khong_co\":5}}]}";
        try {
            SymptomDataset.parse(new StringReader(bad));
            fail("Phải báo lỗi khi bệnh tham chiếu triệu chứng không tồn tại");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("khong_co"));
        }
    }

    @Test
    public void dataset_rejectsCountAboveCases() {
        String bad = "{\"symptoms\":[{\"id\":\"a\",\"name\":\"A\"}],"
                + "\"diseases\":[{\"id\":\"d\",\"name\":\"D\",\"urgency\":1,\"cases\":10,"
                + "\"prior\":{\"dog\":1},\"symptoms\":{\"a\":11}}]}";
        try {
            SymptomDataset.parse(new StringReader(bad));
            fail("Số ca có triệu chứng không được lớn hơn tổng số ca");
        } catch (IllegalStateException expected) {
            // đúng
        }
    }

    // ---------- Hàm phụ ----------

    private SymptomDataset.Disease disease(String id) {
        for (SymptomDataset.Disease d : dataset.diseases) if (d.id.equals(id)) return d;
        throw new AssertionError("Không có bệnh " + id);
    }

    private double probabilityOf(String diseaseId, String species, String... symptoms) {
        for (Prediction p : nb.predict(species, set(symptoms))) {
            if (p.disease.id.equals(diseaseId)) return p.probability;
        }
        throw new AssertionError("Không có bệnh " + diseaseId);
    }

    /** softmax là hàm package-private; test nằm khác package nên gọi qua reflection */
    private static double[] invokeSoftmax(double[] scores) throws Exception {
        java.lang.reflect.Method m = NaiveBayesClassifier.class.getDeclaredMethod("softmax", double[].class);
        m.setAccessible(true);
        return (double[]) m.invoke(null, (Object) scores);
    }
}
