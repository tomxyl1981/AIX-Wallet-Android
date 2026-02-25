package com.aixwallet.crypto.skycoin;

public class CSkycoinSerializer {

    static {
        System.loadLibrary("skycoin_serializer");
    }

    /**
     * Serialize a complete transaction
     * @param innerHashHex Inner hash (32 bytes = 64 hex chars)
     * @param signatureHex Signature (65 bytes = 130 hex chars)
     * @param inputHashHex Input UxID (32 bytes = 64 hex chars)
     * @param toAddress Destination address (Base58)
     * @param coins Amount in droplets
     * @param hours Coin hours
     * @return Serialized transaction hex
     */
    public static native String serializeTransaction(
        String innerHashHex,
        String signatureHex,
        String inputHashHex,
        String toAddress,
        long coins,
        long hours
    );

    /**
     * Calculate SHA256 hash
     * @param dataHex Data to hash in hex
     * @return Hash in hex (32 bytes = 64 chars)
     */
    public static native String sha256(String dataHex);

    /**
     * Calculate inner hash from inputs and outputs
     * @param inputsHex Serialized inputs
     * @param outputsHex Serialized outputs
     * @return Inner hash in hex
     */
    public static native String hashInner(String inputsHex, String outputsHex);

    /**
     * Serialize inputs
     * @param inputHashHex Input UxID hash
     * @return Serialized inputs in hex
     */
    public static native String serializeInputs(String inputHashHex);

    /**
     * Serialize outputs
     * @param address Destination address (Base58)
     * @param coins Amount in droplets
     * @param hours Coin hours
     * @return Serialized outputs in hex
     */
    public static native String serializeOutputs(String address, long coins, long hours);

    /**
     * Serialize multiple outputs (for change address support)
     * @param addresses Comma-separated addresses (Base58)
     * @param coinsArr Comma-separated coin amounts in droplets
     * @param hoursArr Comma-separated coin hours
     * @return Serialized outputs in hex
     */
    public static native String serializeMultipleOutputs(String addresses, String coinsArr, String hoursArr);
}
