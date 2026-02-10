package com.aixwallet.network.model;

import org.json.JSONException;
import org.json.JSONObject;

public class TransactionRequest {
    public String from;
    public String to;
    public double amount;
    public double gasPrice;
    public String network; // e.g., "ethereum", "polygon"

    public TransactionRequest() {
    }

    public TransactionRequest(String from, String to, double amount, double gasPrice, String network) {
        this.from = from;
        this.to = to;
        this.amount = amount;
        this.gasPrice = gasPrice;
        this.network = network;
    }

    public static TransactionRequest fromJson(String json) throws JSONException {
        JSONObject jsonObject = new JSONObject(json);
        TransactionRequest request = new TransactionRequest();
        request.from = jsonObject.optString("from", "");
        request.to = jsonObject.optString("to", "");
        request.amount = jsonObject.optDouble("amount", 0.0);
        request.gasPrice = jsonObject.optDouble("gasPrice", 0.0);
        request.network = jsonObject.optString("network", "");
        return request;
    }

    public String toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("from", from);
        jsonObject.put("to", to);
        jsonObject.put("amount", amount);
        jsonObject.put("gasPrice", gasPrice);
        jsonObject.put("network", network);
        return jsonObject.toString();
    }
}
