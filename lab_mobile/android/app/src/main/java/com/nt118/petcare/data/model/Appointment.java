package com.nt118.petcare.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class Appointment {
    public long id;
    @SerializedName("pet_id") public long petId;
    @SerializedName("clinic_id") public long clinicId;
    @SerializedName("service_name") public String serviceName;
    public long price;
    @SerializedName("start_at") public String startAt;
    @SerializedName("end_at") public String endAt;
    /** PENDING | CONFIRMED | REJECTED | CANCELLED | COMPLETED */
    public String status;
    public String note;
    @SerializedName("cancel_reason") public String cancelReason;
    @SerializedName("pet_name") public String petName;
    @SerializedName("pet_species") public String petSpecies;
    @SerializedName("clinic_name") public String clinicName;
    @SerializedName("clinic_address") public String clinicAddress;
    @SerializedName("doctor_name") public String doctorName;
    @SerializedName("user_name") public String userName;
    @SerializedName("user_phone") public String userPhone;
    /** Thao tác hợp lệ do máy trạng thái trên server trả về → quyết định hiện nút nào */
    @SerializedName("allowed_actions") public List<String> allowedActions;

    public boolean can(String action) {
        return allowedActions != null && allowedActions.contains(action);
    }

    public static class CreateRequest {
        public long petId;
        public long clinicId;
        public long serviceId;
        public Long doctorId; // null = bác sĩ bất kỳ
        public String startAt;
        public String note;
    }

    public static class StatusRequest {
        public final String status;
        public final String reason;

        public StatusRequest(String status, String reason) {
            this.status = status;
            this.reason = reason;
        }
    }
}
