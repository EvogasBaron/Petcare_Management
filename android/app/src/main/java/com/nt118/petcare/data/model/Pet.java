package com.nt118.petcare.data.model;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class Pet implements Serializable {
    public long id;
    public String name;
    /** "dog" | "cat" | "other" */
    public String species;
    public String breed;
    /** "male" | "female" | "unknown" */
    public String gender;
    @SerializedName("birth_date") public String birthDate;
    @SerializedName("avatar_url") public String avatarUrl;
    public String note;
    @SerializedName("latest_weight_kg") public Double latestWeightKg;
    @SerializedName("next_vaccine_due_on") public String nextVaccineDueOn;

    /** Body gửi lên server (tên field dạng camelCase theo API) */
    public static class Request {
        public String name;
        public String species;
        public String breed;
        public String gender;
        public String birthDate;
        public String note;
    }
}
