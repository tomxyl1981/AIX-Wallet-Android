package com.aixwallet.network;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.scalars.ScalarsConverterFactory;

import java.util.concurrent.TimeUnit;

import android.content.Context;
import android.util.Log;

public class AixApiClient {
    private static final String BASE_URL = "http://104.129.183.125:8220/";  // 使用指定的API端点
    private static AixService apiService;

    public static AixService getApiService() {
        if (apiService == null) {
            synchronized (AixApiClient.class) {
                if (apiService == null) {
                    HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
                    // 检测应用是否处于调试模式
                    boolean isDebug = isDebugEnabled();
                    logging.setLevel(isDebug ? HttpLoggingInterceptor.Level.BODY : HttpLoggingInterceptor.Level.HEADERS);

                    OkHttpClient client = new OkHttpClient.Builder()
                            .addInterceptor(logging)
                            .connectTimeout(30, TimeUnit.SECONDS)
                            .readTimeout(30, TimeUnit.SECONDS)
                            .writeTimeout(30, TimeUnit.SECONDS)
                            .build();

                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(BASE_URL)
                            .client(client)
                            .addConverterFactory(ScalarsConverterFactory.create())
                            .build();

                    apiService = retrofit.create(AixService.class);
                }
            }
        }
        return apiService;
    }

    // 检测应用是否在调试模式下运行
    private static boolean isDebugEnabled() {
        try {
            Class<?> buildConfigClass = Class.forName("com.aixwallet.BuildConfig");
            java.lang.reflect.Field debugField = buildConfigClass.getField("DEBUG");
            return (Boolean) debugField.get(null);
        } catch (ClassNotFoundException | NoSuchFieldException | IllegalAccessException e) {
            Log.w("AixApiClient", "Could not determine debug mode, defaulting to false", e);
            return false; // 默认不启用详细日志
        }
    }

    public static void reset() {
        apiService = null;
    }
}