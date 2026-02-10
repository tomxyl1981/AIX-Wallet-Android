package com.aixwallet.network.model;

import org.json.JSONException;
import org.json.JSONObject;

public class AixAddress {
    public String address;
    public String publicKey;
    public String privateKey;

    public AixAddress() {
    }

    public AixAddress(String address, String publicKey, String privateKey) {
        this.address = address;
        this.publicKey = publicKey;
        this.privateKey = privateKey;
    }

    public static AixAddress fromJson(String json) throws JSONException {
        JSONObject jsonObject = new JSONObject(json);
        AixAddress aixAddress = new AixAddress();
        aixAddress.address = jsonObject.optString("address", "");
        aixAddress.publicKey = jsonObject.optString("publicKey", "");
        aixAddress.privateKey = jsonObject.optString("privateKey", "");
        return aixAddress;
    }

    public String toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("address", address);
        jsonObject.put("publicKey", publicKey);
        jsonObject.put("privateKey", privateKey);
        return jsonObject.toString();
    }
}
