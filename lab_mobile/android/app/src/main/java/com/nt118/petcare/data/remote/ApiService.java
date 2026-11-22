package com.nt118.petcare.data.remote;

import com.nt118.petcare.data.model.Appointment;
import com.nt118.petcare.data.model.AuthModels;
import com.nt118.petcare.data.model.Clinic;
import com.nt118.petcare.data.model.HomeSummary;
import com.nt118.petcare.data.model.Pet;
import com.nt118.petcare.data.model.Slot;
import com.nt118.petcare.data.model.User;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Khai báo REST API của back-end PetCare (Retrofit sinh code gọi HTTP). */
public interface ApiService {

    // ---------- Tài khoản ----------
    @POST("auth/login")
    Call<AuthModels.AuthResponse> login(@Body AuthModels.LoginRequest body);

    @POST("auth/register")
    Call<AuthModels.AuthResponse> register(@Body AuthModels.RegisterRequest body);

    @GET("auth/me")
    Call<User> me();

    // ---------- Trang chủ ----------
    @GET("home")
    Call<HomeSummary> home();

    // ---------- Thú cưng ----------
    @GET("pets")
    Call<List<Pet>> getPets();

    @POST("pets")
    Call<Pet> createPet(@Body Pet.Request body);

    @PUT("pets/{id}")
    Call<Pet> updatePet(@Path("id") long id, @Body Pet.Request body);

    @DELETE("pets/{id}")
    Call<Void> deletePet(@Path("id") long id);

    // ---------- Phòng khám ----------
    @GET("clinics")
    Call<List<Clinic>> searchClinics(@Query("lat") Double lat, @Query("lng") Double lng,
                                     @Query("radiusKm") Double radiusKm, @Query("q") String q);

    @GET("clinics/{id}")
    Call<Clinic> getClinic(@Path("id") long id);

    /** ★1 Khung giờ trống (doctorId null = gộp mọi bác sĩ) */
    @GET("clinics/{id}/slots")
    Call<Slot.Response> getSlots(@Path("id") long clinicId, @Query("serviceId") long serviceId,
                                 @Query("doctorId") Long doctorId, @Query("date") String date);

    // ---------- Lịch hẹn ----------
    /** ★1 Đặt lịch – Idempotency-Key chống tạo trùng khi bấm 2 lần / mạng gửi lại */
    @POST("appointments")
    Call<Appointment> createAppointment(@Header("Idempotency-Key") String idempotencyKey,
                                        @Body Appointment.CreateRequest body);

    @GET("appointments/mine")
    Call<List<Appointment>> myAppointments(@Query("scope") String scope);

    @GET("appointments/clinic")
    Call<List<Appointment>> clinicAppointments(@Query("date") String date, @Query("status") String status);

    @PATCH("appointments/{id}/status")
    Call<Appointment> changeStatus(@Path("id") long id, @Body Appointment.StatusRequest body);
}
