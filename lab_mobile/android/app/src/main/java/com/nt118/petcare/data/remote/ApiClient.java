package com.nt118.petcare.data.remote;

import com.nt118.petcare.BuildConfig;
import com.nt118.petcare.data.local.SessionManager;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Cấu hình Retrofit + OkHttp.
 * AuthInterceptor tự gắn "Authorization: Bearer <JWT>" vào mọi request khi đã đăng nhập.
 */
public final class ApiClient {
    private static ApiService service;

    private ApiClient() {}

    public static void init(SessionManager session) {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BODY : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    Request original = chain.request();
                    String token = session.getToken();
                    if (token == null) return chain.proceed(original);
                    return chain.proceed(original.newBuilder()
                            .header("Authorization", "Bearer " + token)
                            .build());
                })
                .addInterceptor(logging)
                .build();

        service = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
    }

    public static ApiService api() {
        return service;
    }
}
