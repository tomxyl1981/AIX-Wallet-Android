package com.aixwallet.wallet;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.aixwallet.network.SkycoinApiService;
import com.aixwallet.crypto.skycoin.SkycoinTransaction;
import com.aixwallet.crypto.skycoin.SkycoinEncoder;
import com.aixwallet.crypto.skycoin.SkycoinWallet;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class TransactionSender {
    private static final String TAG = "TransactionSender";
    private final WalletManager walletManager;
    private final Handler mainHandler;
    private final Context context;
    private final OkHttpClient httpClient;
    
    // Store key values for error debugging
    private String lastInnerHash = "";
    private String lastHashToSign = "";
    private String lastPublicKey = "";
    private String lastSignature = "";
    private String lastError = "";

    public interface TransactionCallback {
        void onProgress(String message);
        void onSuccess(String txid);
        void onError(String error);
    }

    public interface DebugCallback {
        void onDebug(String message);
    }

    private DebugCallback debugCallback;

    public void setDebugCallback(DebugCallback callback) {
        this.debugCallback = callback;
    }

    private void debug(String msg) {
        Log.d(TAG, msg);
        if (debugCallback != null) {
            mainHandler.post(() -> debugCallback.onDebug(msg));
        }
    }

    public TransactionSender(WalletManager walletManager, Context context) {
        this.walletManager = walletManager;
        this.context = context;
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public void sendTransaction(String fromAddress, String toAddress, long amountInDroplets, 
                               TransactionCallback callback) {
        debug("=== Starting transaction send process ===");
        debug("FROM: " + fromAddress);
        debug("TO: " + toAddress);
        debug("AMOUNT: " + amountInDroplets + " droplets");

        callback.onProgress("Getting wallet balance...");
        
        // 获取余额和UTXO
        SkycoinApiService apiService = new SkycoinApiService();
        apiService.getUxOuts(fromAddress, new SkycoinApiService.UxOutsCallback() {
            @Override
            public void onSuccess(List<SkycoinApiService.UxOut> uxouts) {
                debug("Got " + uxouts.size() + " UTXOs");
                
                callback.onProgress("Selecting UTXOs...");
                
                // 选择合适的UTXO
                List<SkycoinApiService.UxOut> selectedUtxos = selectUtxos(uxouts, amountInDroplets);
                
                if (selectedUtxos.isEmpty()) {
                    callback.onError("Insufficient funds");
                    return;
                }
                
                long totalSelected = 0;
                for (SkycoinApiService.UxOut ux : selectedUtxos) {
                    totalSelected += ux.coins;
                }
                
                Log.d(TAG, "Selected " + selectedUtxos.size() + " UTXOs totaling " + totalSelected);
                
                callback.onProgress("Creating transaction on server...");
                
                // 使用服务器API创建和注入交易
                buildAndSignTransaction(selectedUtxos, fromAddress, toAddress, amountInDroplets, callback);
            }

            @Override
            public void onError(String error) {
                debug("ERROR: Failed to get UTXOs: " + error);
                callback.onError("Failed to get UTXOs: " + error);
            }
        });
    }

    private List<SkycoinApiService.UxOut> selectUtxos(List<SkycoinApiService.UxOut> uxouts, long targetAmount) {
        List<SkycoinApiService.UxOut> selected = new ArrayList<>();
        long total = 0;
        
        // 简单的贪婪算法：选择足够覆盖目标金额的UTXO
        for (SkycoinApiService.UxOut ux : uxouts) {
            if (total >= targetAmount) {
                break;
            }
            selected.add(ux);
            total += ux.coins;
        }
        
        return selected;
    }

    private void buildAndSignTransaction(List<SkycoinApiService.UxOut> selectedUtxos, String fromAddress, 
                                       String toAddress, long amountToSendDroplets, TransactionCallback callback) {
        try {
            debug("=== Building transaction binary ===");
            
            // 计算总输入金额（droplets）
            long totalInputDroplets = 0;
            for (SkycoinApiService.UxOut uxOut : selectedUtxos) {
                totalInputDroplets += uxOut.coins;
            }
            
            // amountToSendDroplets 已经是 droplets 单位
            long changeAmountDroplets = totalInputDroplets - amountToSendDroplets;
            
            // 构建未序列化的交易JSON文档
            JSONObject txJson = new JSONObject();
            txJson.put("type", 0);
            txJson.put("version", 0);
            
            JSONArray inputsArray = new JSONArray();
            for (SkycoinApiService.UxOut uxOut : selectedUtxos) {
                JSONObject inputObj = new JSONObject();
                inputObj.put("uxid", uxOut.hash);
                inputObj.put("srcTransaction", uxOut.srcTransaction);
                // 转换为 AIX（除以 1,000,000）
                inputObj.put("coins", uxOut.coins / 1000000);
                inputObj.put("hours", uxOut.hours);
                inputObj.put("address", uxOut.address);
                inputsArray.put(inputObj);
            }
            txJson.put("inputs", inputsArray);
            
            // 计算 total hours
            long totalInputHours = 0;
            for (SkycoinApiService.UxOut uxOut : selectedUtxos) {
                totalInputHours += uxOut.hours;
            }
            
            // 计算 hours 分配:
            // 收款方现在币时 = totalInputHours / 4 (取整)
            // 找零方现在币时 = totalInputHours / 4 (取整，与收款方相等)
            long recipientHours = totalInputHours / 4;
            long changeHours = recipientHours;
            
            JSONArray outputsArray = new JSONArray();
            JSONObject outputTo = new JSONObject();
            outputTo.put("address", toAddress);
            // 收款地址：coins转换为AIX单位
            outputTo.put("coins", amountToSendDroplets / 1000000);
            outputTo.put("hours", recipientHours);
            outputsArray.put(outputTo);
            
            if (changeAmountDroplets > 0) {
                JSONObject outputChange = new JSONObject();
                outputChange.put("address", fromAddress);
                // 找零地址（send from）：coins已经是AIX单位
                outputChange.put("coins", changeAmountDroplets / 1000000);
                outputChange.put("hours", changeHours);
                outputsArray.put(outputChange);
            }
            txJson.put("outputs", outputsArray);
            
            txJson.put("totalInput", totalInputDroplets / 1000000);
            txJson.put("amountToSend", amountToSendDroplets / 1000000);
            txJson.put("changeAmount", changeAmountDroplets / 1000000);
            txJson.put("fromAddress", fromAddress);
            txJson.put("toAddress", toAddress);
            
            debug("=== TRANSACTION JSON (BEFORE SERIALIZATION) ===");
            debug(txJson.toString(2));
            
            // 创建交易对象（序列化用 droplets 单位）
            SkycoinTransaction.Transaction tx = new SkycoinTransaction.Transaction();
            
            // 获取当前钱包的公钥
            Wallet wallet = walletManager.getCurrentWallet();
            byte[] pubkeyBytes = wallet.getPublicKeyBytes();
            
            // 计算21字节地址 (version + pubkey hash)
            byte[] fromAddressBytes21 = SkycoinWallet.getAddressBytes21(pubkeyBytes);
            
            // 添加输入
            for (SkycoinApiService.UxOut uxOut : selectedUtxos) {
                tx.inputs.add(uxOut.hash);
            }
            
            // 添加输出：收款地址（已经是 droplets 单位）
            // 需要计算收款地址的21字节
            byte[] toAddressBytes21 = SkycoinWallet.getAddressBytes21FromAddress(toAddress);
            tx.outputs.add(new SkycoinTransaction.TransactionOutput(toAddress, amountToSendDroplets, recipientHours, toAddressBytes21));
            
            // 添加找零输出（用 droplets 单位）
            if (changeAmountDroplets > 0) {
                tx.outputs.add(new SkycoinTransaction.TransactionOutput(fromAddress, changeAmountDroplets, changeHours, fromAddressBytes21));
                debug("[CRITICAL] Change output address: " + fromAddress);
                debug("[CRITICAL] Change amount: " + changeAmountDroplets + " droplets (" + (changeAmountDroplets / 1000000.0) + " AIX)");
                debug("[CRITICAL] Change hours: " + changeHours);
            }
            
            debug("[CRITICAL] Recipient hours: " + recipientHours);
            debug("[CRITICAL] Change hours: " + changeHours);
            
            // 设置调试回调 - 必须在这里设置，以便 hashInner 中的 C JNI 日誌能顯示
            SkycoinTransaction.setDebugCallback(new SkycoinTransaction.DebugCallback() {
                @Override
                public void onDebug(String message) {
                    debug(message);
                }
            });
            
            // 计算inner hash
            byte[] innerHashBytes = tx.hashInner();
            tx.innerHash = bytesToHex(innerHashBytes);
            lastInnerHash = tx.innerHash;
            
            debug("INNER HASH: " + tx.innerHash);
            
            // 获取钱包私钥并签名
            String privateKey = getWalletPrivateKey(fromAddress);
            if (privateKey == null || privateKey.isEmpty()) {
                debug("ERROR: Could not get private key for address: " + fromAddress);
                callback.onError("Could not get private key for signing");
                return;
            }

            // 验证私钥对应的地址与发送方地址匹配
            String derivedAddress = SkycoinWallet.generateAddressFromPrivateKey(privateKey);
            if (!fromAddress.equals(derivedAddress)) {
                debug("ERROR: Private key does not match fromAddress!");
                debug("From address: " + fromAddress);
                debug("Derived from private key: " + derivedAddress);
                callback.onError("Private key does not match sender address. Please check your wallet.");
                return;
            }

            debug("=== SIGNING DEBUG INFO ===");
            debug("Wallet address: " + fromAddress);
            debug("UTXO address: " + (selectedUtxos.size() > 0 ? selectedUtxos.get(0).address : "N/A"));
            debug("Private key: " + privateKey);
            debug("Private key length: " + privateKey.length());
            debug("Derived address from private key: " + derivedAddress);
            
            // 检查所有 UTXO 地址是否与发送方地址匹配
            boolean allUtxoAddressesMatch = true;
            for (int i = 0; i < selectedUtxos.size(); i++) {
                SkycoinApiService.UxOut ux = selectedUtxos.get(i);
                if (!fromAddress.equals(ux.address)) {
                    debug("ERROR: UTXO[" + i + "] address (" + ux.address + ") does not match fromAddress!");
                    allUtxoAddressesMatch = false;
                }
            }
            
            if (!allUtxoAddressesMatch) {
                debug("ERROR: Some UTXOs belong to different addresses!");
                debug("This usually means the wallet is not synchronized with the blockchain.");
                debug("Please check if you have the correct wallet seed.");
                callback.onError("UTXO addresses do not match sender address. Please check your wallet balance and try again.");
                return;
            }
            
            // 检查地址匹配
            if (selectedUtxos.size() > 0) {
                String utxoAddr = selectedUtxos.get(0).address;
                if (!fromAddress.equals(utxoAddr)) {
                    debug("WARNING: Wallet address does NOT match UTXO address!");
                    debug("This will cause 'Signature not valid' error!");
                } else {
                    debug("OK: Wallet address matches UTXO address");
                }
            }
            
            // 显示交易详情
            debug("=== TRANSACTION DETAILS ===");
            debug("Number of inputs: " + tx.inputs.size());
            debug("Number of outputs: " + tx.outputs.size());
            debug("[CRITICAL] FROM address: " + fromAddress);
            debug("[CRITICAL] TO address: " + toAddress);
            for (int i = 0; i < tx.outputs.size(); i++) {
                SkycoinTransaction.TransactionOutput out = tx.outputs.get(i);
                debug("Output[" + i + "]: address=" + out.address + ", coins=" + out.coins + ", hours=" + out.hours);
                // 安全检查：找零地址必须与 FROM 地址一致
                if (i > 0 && !out.address.equals(fromAddress)) {
                    debug("[CRITICAL WARNING] Output[" + i + "] address does NOT match FROM address!");
                    debug("[CRITICAL WARNING] Expected: " + fromAddress);
                    debug("[CRITICAL WARNING] Actual: " + out.address);
                    debug("[CRITICAL WARNING] TRANSACTION ABORTED - Funds would be lost!");
                    callback.onError("Change address mismatch - transaction aborted to prevent fund loss");
                    return;
                }
            }
            
            // 对每个输入签名 - 使用本地 Go 兼容签名
            for (int i = 0; i < tx.inputs.size(); i++) {
                String inputHash = tx.inputs.get(i);
                byte[] inputHashBytes = hexToBytes(inputHash);
                byte[] hashToSign = addSHA256(innerHashBytes, inputHashBytes);
                String hashToSignHex = bytesToHex(hashToSign);
                lastHashToSign = hashToSignHex;
                debug("Hash to sign[" + i + "]: " + hashToSignHex);
                
                String signature = null;
                
                // 使用本地 Go 兼容签名
                try {
                    debug("Using Go-compatible signature (local)...");
                    byte[] hashBytes = hexToBytes(hashToSignHex);
                    byte[] privBytes = hexToBytes(privateKey);
                    byte[] localSig = com.aixwallet.crypto.skycoin.GoCompatibleSignature.sign(hashBytes, privBytes);
                    if (localSig != null && localSig.length == 65) {
                        signature = bytesToHex(localSig);
                        debug("✅ Go-compatible signature: " + signature.substring(0, 32) + "...");
                    }
                } catch (Exception e) {
                    debug("❌ Go-compatible signature failed: " + e.getMessage());
                    e.printStackTrace();
                }
                
                // 如果失败，回退到 Java 签名
                if (signature == null || signature.isEmpty()) {
                    debug("Using Java signature (fallback)...");
                    try {
                        signature = SkycoinTransaction.signHash(hashToSign, privateKey);
                        debug("✅ Java signature: " + signature.substring(0, 32) + "...");
                    } catch (Exception e) {
                        debug("❌ Java signature failed: " + e.getMessage());
                        callback.onError("Failed to sign: " + e.getMessage());
                        return;
                    }
                }
                
                lastSignature = signature;
                tx.sigs.add(signature);
                debug("SIG[" + i + "]: " + signature);
            }
            
            // 序列化交易
            debug("=== SERIALIZING TRANSACTION ===");
            debug("Transaction innerHash: " + tx.innerHash);
            debug("Transaction sigs count: " + tx.sigs.size());
            debug("Transaction inputs count: " + tx.inputs.size());
            debug("Transaction outputs count: " + tx.outputs.size());
            
            byte[] serializedTx = tx.serialize();
            String rawtxHex = bytesToHex(serializedTx);
            
            debug("SERIALIZED TX (hex): " + rawtxHex);
            debug("TX LENGTH: " + serializedTx.length + " bytes");
            
            // 反序列化验证
            debug("=== VERIFICATION ===");
            debug("Serialized bytes breakdown:");
            debug("  Bytes 0-3 (Length, little-endian): " + rawtxHex.substring(0, 8));
            debug("  Byte 4 (Type): " + rawtxHex.substring(8, 10));
            debug("  Bytes 5-36 (InnerHash): " + rawtxHex.substring(10, 74));
            debug("  Remaining: signatures + inputs + outputs");
            
            // 注入交易 - 使用JSON格式 {"rawtx": "hex_string"}
            JSONObject requestBody = new JSONObject();
            requestBody.put("rawtx", rawtxHex);
            String jsonBody = requestBody.toString();
            
            debug("=== Injecting transaction ===");
            debug("POST URL: http://104.129.182.5:6789/AIX/injectTransaction");
            debug("POST BODY: " + jsonBody);
            
            Request request = new Request.Builder()
                .url("http://104.129.182.5:6789/AIX/injectTransaction")
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                    jsonBody, 
                    MediaType.parse("application/json")
                ))
                .build();
            
            httpClient.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    debug("ERROR: Failed to inject transaction: " + e.getMessage());
                    mainHandler.post(() -> callback.onError("Failed to inject transaction: " + e.getMessage()));
                }
                
                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    try {
                        String responseBody = response.body().string();
                        debug("RESPONSE: " + responseBody);
                        
                        if (!response.isSuccessful()) {
                            debug("ERROR: Server returned " + response.code());
                            // Print LastError for debugging
                            System.out.println("[LastError] INNER HASH: " + lastInnerHash);
                            System.out.println("[LastError] Hash to sign: " + lastHashToSign);
                            System.out.println("[LastError] PUBLIC KEY: " + lastPublicKey);
                            System.out.println("[LastError] Final Signature: " + lastSignature);
                            mainHandler.post(() -> callback.onError("Server error: " + response.code() + " - " + responseBody));
                            return;
                        }
                        
                        debug("SUCCESS: Transaction injected");
                        mainHandler.post(() -> callback.onSuccess(responseBody));
                        
                    } catch (Exception e) {
                        debug("ERROR: Processing response: " + e.getMessage());
                        mainHandler.post(() -> callback.onError("Error processing response: " + e.getMessage()));
                    }
                }
            });
            
        } catch (Exception e) {
            debug("ERROR: Failed to build transaction: " + e.getMessage());
            e.printStackTrace();
            callback.onError("Failed to build transaction: " + e.getMessage());
        }
    }
    
    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
    
    private static byte[] hexToBytes(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            return new byte[0];
        }
        byte[] result = new byte[hex.length() / 2];
        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return result;
    }
    
    private static byte[] addSHA256(byte[] a, byte[] b) {
        byte[] combined = new byte[a.length + b.length];
        System.arraycopy(a, 0, combined, 0, a.length);
        System.arraycopy(b, 0, combined, a.length, b.length);
        return sha256(combined);
    }
    
    private static byte[] sha256(byte[] data) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            return digest.digest(data);
        } catch (Exception e) {
            return new byte[32];
        }
    }
    
    private String getWalletPrivateKey(String address) {
        // 从WalletManager获取当前钱包的私钥
        try {
            Wallet wallet = walletManager.getCurrentWallet();
            if (wallet == null) {
                debug("ERROR: No current wallet");
                return null;
            }
            // 显示公钥和私钥用于调试
            String publicKey = wallet.getPublicKey();
            String privateKey = wallet.getPrivateKey();
            lastPublicKey = publicKey != null ? publicKey : "";
            
            // 输出到控制台
            System.out.println("=== WALLET KEYS ===");
            System.out.println("PUBLIC KEY: " + (publicKey != null ? publicKey : "null"));
            System.out.println("PUBLIC KEY length: " + (publicKey != null ? publicKey.length() : 0));
            System.out.println("PRIVATE KEY: " + (privateKey != null ? privateKey : "null"));
            System.out.println("PRIVATE KEY length: " + (privateKey != null ? privateKey.length() : 0));
            System.out.println("===================");
            
            debug("PUBLIC KEY from wallet: " + (publicKey != null ? publicKey : "null"));
            debug("PUBLIC KEY length: " + (publicKey != null ? publicKey.length() : 0));
            debug("Got private key from wallet: " + (privateKey != null ? privateKey : "null"));
            debug("Private key length: " + (privateKey != null ? privateKey.length() : 0));
            return privateKey;
        } catch (Exception e) {
            debug("ERROR getting private key: " + e.getMessage());
            return null;
        }
    }
    
    // 远程签名服务器地址
    private static final String REMOTE_SIGN_SERVER = "http://192.168.1.72:8080/sign";
    
    /**
     * 使用远程 Go 服务器签名
     */
    private String signWithRemoteServer(String hashHex, String privateKeyHex) {
        try {
            debug("Remote sign request to: " + REMOTE_SIGN_SERVER);
            
            JSONObject requestBody = new JSONObject();
            requestBody.put("hash", hashHex);
            requestBody.put("privateKey", privateKeyHex);
            
            Request request = new Request.Builder()
                .url(REMOTE_SIGN_SERVER)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(
                    requestBody.toString(),
                    MediaType.parse("application/json")
                ))
                .build();
            
            Response response = httpClient.newCall(request).execute();
            String responseBody = response.body().string();
            
            debug("Remote sign response: " + responseBody);
            
            JSONObject jsonResponse = new JSONObject(responseBody);
            if (jsonResponse.has("error") && !jsonResponse.isNull("error")) {
                debug("Remote sign error: " + jsonResponse.getString("error"));
                return null;
            }
            
            return jsonResponse.getString("signature");
            
        } catch (Exception e) {
            debug("Remote sign exception: " + e.getMessage());
            return null;
        }
    }
}
