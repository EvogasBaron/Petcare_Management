package com.nt118.petcare.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Chuyển một Retrofit Call thành LiveData&lt;Resource&gt;.
 *
 * Đa luồng: call.enqueue() chạy request trên thread nền của OkHttp (không chặn UI thread);
 * callback trả kết quả về main thread, sau đó postValue() đẩy cho UI.
 */
public final class ApiCaller {
    private ApiCaller() {}

    public static <T> LiveData<Resource<T>> call(Call<T> call) {
        MutableLiveData<Resource<T>> live = new MutableLiveData<>();
        into(call, live);
        return live;
    }

    /** Ghi kết quả vào một LiveData có sẵn (ViewModel giữ LiveData, gọi lại nhiều lần khi refresh). */
    public static <T> void into(Call<T> call, MutableLiveData<Resource<T>> live) {
        live.setValue(Resource.loading());
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> c, @NonNull Response<T> response) {
                if (response.isSuccessful()) {
                    live.postValue(Resource.success(response.body()));
                } else {
                    live.postValue(Resource.error(parseError(response), response.code()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> c, @NonNull Throwable t) {
                live.postValue(Resource.error("Không kết nối được máy chủ", 0));
            }
        });
    }

    /** Server trả lỗi dạng { "error": "...", "details": [{ field, message }] } */
    static String parseError(Response<?> response) {
        try (okhttp3.ResponseBody body = response.errorBody()) {
            if (body == null) return "Lỗi " + response.code();
            JsonObject json = JsonParser.parseString(body.string()).getAsJsonObject();
            String msg = json.has("error") ? json.get("error").getAsString() : "Lỗi " + response.code();
            if (json.has("details") && json.get("details").isJsonArray()
                    && json.getAsJsonArray("details").size() > 0) {
                msg += ": " + json.getAsJsonArray("details").get(0).getAsJsonObject().get("message").getAsString();
            }
            return msg;
        } catch (Exception e) {
            return "Lỗi " + response.code();
        }
    }
}
