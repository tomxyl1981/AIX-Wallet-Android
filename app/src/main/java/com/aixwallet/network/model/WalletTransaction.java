package com.aixwallet.network.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class WalletTransaction {
    public String txid;
    public String hash;
    public String from;
    public String to;
    public double amount;
    public double fee;
    public int confirmations;
    public int blockHeight;
    public long timestamp;
    public String status; // pending, confirmed, failed
    public List<Input> inputs;
    public List<Output> outputs;

    public static class Input {
        public String address;
        public double value;
        public String txid;
    }

    public static class Output {
        public String address;
        public double value;
    }

    public static WalletTransaction fromJson(String json) throws JSONException {
        JSONObject jsonObject = new JSONObject(json);
        WalletTransaction transaction = new WalletTransaction();
        
        transaction.txid = jsonObject.optString("txid", "");
        transaction.hash = jsonObject.optString("hash", "");
        transaction.from = jsonObject.optString("from", "");
        transaction.to = jsonObject.optString("to", "");
        transaction.amount = jsonObject.optDouble("amount", 0.0);
        transaction.fee = jsonObject.optDouble("fee", 0.0);
        transaction.confirmations = jsonObject.optInt("confirmations", 0);
        transaction.blockHeight = jsonObject.optInt("blockHeight", 0);
        transaction.timestamp = jsonObject.optLong("timestamp", 0L);
        transaction.status = jsonObject.optString("status", "pending");
        
        // Parse inputs
        transaction.inputs = new ArrayList<>();
        JSONArray inputsArray = jsonObject.optJSONArray("inputs");
        if (inputsArray != null) {
            for (int i = 0; i < inputsArray.length(); i++) {
                JSONObject inputObj = inputsArray.getJSONObject(i);
                Input input = new Input();
                input.address = inputObj.optString("address", "");
                input.value = inputObj.optDouble("value", 0.0);
                input.txid = inputObj.optString("txid", "");
                transaction.inputs.add(input);
            }
        }
        
        // Parse outputs
        transaction.outputs = new ArrayList<>();
        JSONArray outputsArray = jsonObject.optJSONArray("outputs");
        if (outputsArray != null) {
            for (int i = 0; i < outputsArray.length(); i++) {
                JSONObject outputObj = outputsArray.getJSONObject(i);
                Output output = new Output();
                output.address = outputObj.optString("address", "");
                output.value = outputObj.optDouble("value", 0.0);
                transaction.outputs.add(output);
            }
        }
        
        return transaction;
    }

    public String toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("txid", txid);
        jsonObject.put("hash", hash);
        jsonObject.put("from", from);
        jsonObject.put("to", to);
        jsonObject.put("amount", amount);
        jsonObject.put("fee", fee);
        jsonObject.put("confirmations", confirmations);
        jsonObject.put("blockHeight", blockHeight);
        jsonObject.put("timestamp", timestamp);
        jsonObject.put("status", status);
        
        // Convert inputs to JSON
        JSONArray inputsArray = new JSONArray();
        if (inputs != null) {
            for (Input input : inputs) {
                JSONObject inputObj = new JSONObject();
                inputObj.put("address", input.address);
                inputObj.put("value", input.value);
                inputObj.put("txid", input.txid);
                inputsArray.put(inputObj);
            }
        }
        jsonObject.put("inputs", inputsArray);
        
        // Convert outputs to JSON
        JSONArray outputsArray = new JSONArray();
        if (outputs != null) {
            for (Output output : outputs) {
                JSONObject outputObj = new JSONObject();
                outputObj.put("address", output.address);
                outputObj.put("value", output.value);
                outputsArray.put(outputObj);
            }
        }
        jsonObject.put("outputs", outputsArray);
        
        return jsonObject.toString();
    }
}
