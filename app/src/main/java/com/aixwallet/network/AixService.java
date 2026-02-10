package com.aixwallet.network;

import retrofit2.Call;
import retrofit2.http.*;

public interface AixService {
    // Wallet Address API
    @GET("api/wallet/address")
    Call<String> getAddress();

    @GET("api/wallet/address/{address}")
    Call<String> getAddress(@Path("address") String address);

    // Balance API
    @GET("api/wallet/balance/{address}")
    Call<String> getBalance(@Path("address") String address);

    @GET("api/wallet/balance")
    Call<String> getCurrentBalance();

    // Transactions API
    @GET("api/wallet/transactions/{address}")
    Call<String> getTransactions(@Path("address") String address);

    @GET("api/wallet/transactions/{address}?limit={limit}&offset={offset}")
    Call<String> getTransactions(
        @Path("address") String address,
        @Path("limit") int limit,
        @Path("offset") int offset
    );

    // Send Transaction API
    @POST("api/wallet/send")
    @Headers({"Content-Type: application/json"})
    Call<String> sendTransaction(@Body String jsonRequest);

    // WebSocket API
    @Streaming
    @GET("ws/api/wallet/websocket")
    retrofit2.Call<retrofit2.Response<java.io.InputStream>> watchWallet(
        @Header("Authorization") String token
    );
}
