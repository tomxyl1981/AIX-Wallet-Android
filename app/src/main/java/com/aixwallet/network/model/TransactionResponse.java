package com.aixwallet.network.model;

import org.json.JSONException;
import org.json.JSONObject;

public class TransactionResponse {
    public String txid;
    public String status;
    public String message;
    public long timestamp;

    public TransactionResponse() {
    }

    public TransactionResponse(String txid, String status, String message) {
        this.txid = txid;
        this.status = status;
        this.message = message;
        this.timestamp = System.currentTimeMillis();
    }

    public static TransactionResponse fromJson(String json) throws JSONException {
        JSONObject jsonObject = new JSONObject(json);
        TransactionResponse response = new TransactionResponse();
        response.txid = jsonObject.optString("txid", "");
        response.status = jsonObject.optString("status", "");
        response.message = jsonObject.optString("message", "");
        response.timestamp = jsonObject.optLong("timestamp", System.currentTimeMillis());
        return response;
    }

    public String toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("txid", txid);
        jsonObject.put("status", status);
        jsonObject.put("message", message);
        jsonObject.put("timestamp", timestamp);
        return jsonObject.toString();
    }
}
