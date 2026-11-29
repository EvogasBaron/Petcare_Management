package com.nt118.petcare.data.model;

import com.google.gson.annotations.SerializedName;

public class User {
    public long id;
    public String email;
    @SerializedName("full_name") public String fullName;
    public String phone;
    @SerializedName("avatar_url") public String avatarUrl;
    /** "user" | "clinic" | "admin" */
    public String role;
    @SerializedName("clinic_id") public Long clinicId;

    public boolean isClinic() { return "clinic".equals(role); }
    public boolean isAdmin() { return "admin".equals(role); }
}
