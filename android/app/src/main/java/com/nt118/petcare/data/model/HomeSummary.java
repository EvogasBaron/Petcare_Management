package com.nt118.petcare.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Dữ liệu trang chủ "Hôm nay" – server gom trong 1 request. */
public class HomeSummary {
    public List<Pet> pets;
    @SerializedName("upcoming_appointments") public List<Appointment> upcomingAppointments;
    @SerializedName("vaccines_due") public List<VaccineDue> vaccinesDue;
    @SerializedName("month_spending") public long monthSpending;

    public static class VaccineDue {
        @SerializedName("pet_name") public String petName;
        @SerializedName("vaccine_name") public String vaccineName;
        @SerializedName("next_due_on") public String nextDueOn;
        @SerializedName("days_left") public int daysLeft;
    }
}
