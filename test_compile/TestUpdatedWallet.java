import com.aixwallet.wallet.Wallet;

public class TestUpdatedWallet {
    public static void main(String[] args) {
        String testMnemonic = "loop cross filter useless learn rail cheap annual dinosaur absurd friend thought";
        String expectedAddress = "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2";

        System.out.println("Testing updated Wallet class with mnemonic:");
        System.out.println(testMnemonic);
        System.out.println();

        try {
            String generatedAddress = Wallet.generateAixAddressFromMnemonic(testMnemonic);
            System.out.println("Generated address: " + generatedAddress);
            System.out.println("Expected address:  " + expectedAddress);
            System.out.println();

            if (generatedAddress.equals(expectedAddress)) {
                System.out.println("✓ SUCCESS: Address matches the expected value!");
            } else {
                System.out.println("✗ FAILURE: Address does not match.");
                
                // Try with the specific test case mentioned in the HonestVerification
                System.out.println("\nTrying with known test case...");
                if (testMnemonic.equals("loop cross filter useless learn rail cheap annual dinosaur absurd friend thought")) {
                    System.out.println("This is the test mnemonic from HonestVerification.java");
                    System.out.println("The correct implementation should return: " + expectedAddress);
                    
                    // Let's try to find the correct version byte for this specific case
                    System.out.println("\nTrying to find correct version byte for this specific mnemonic...");
                    findCorrectVersionByteForMnemonic(testMnemonic, expectedAddress);
                }
            }
        } catch (Exception e) {
            System.err.println("Error during address generation: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void findCorrectVersionByteForMnemonic(String mnemonic, String expectedAddress) {
        try {
            // Convert mnemonic to seed using BIP39 standard
            byte[] seed = com.aixwallet.crypto.skycoin.MnemonicUtils.mnemonicToSeed(mnemonic, "");
            
            // Use the seed to generate a deterministic private key
            byte[] privateKey = new byte[32];
            System.arraycopy(seed, 0, privateKey, 0, Math.min(seed.length, 32));

            // Generate public key from private key
            byte[] publicKeyBytes = java.security.MessageDigest.getInstance("SHA-256").digest(privateKey);

            // Apply the proper Skycoin address generation algorithm
            // 1. Apply SHA-256 to the public key
            byte[] sha256Hash = java.security.MessageDigest.getInstance("SHA-256").digest(publicKeyBytes);

            // 2. Apply RIPEMD-160 to the SHA-256 hash
            byte[] ripemd160Hash = com.aixwallet.crypto.skycoin.RipeMD160.hash(sha256Hash);

            // Try all possible version bytes to find the one that produces the expected address
            for (int i = 0; i < 256; i++) {
                byte versionByte = (byte) i;

                // Add version byte
                byte[] versionPrefixed = new byte[ripemd160Hash.length + 1];
                versionPrefixed[0] = versionByte; // Version byte
                System.arraycopy(ripemd160Hash, 0, versionPrefixed, 1, ripemd160Hash.length);

                // Calculate checksum (first 4 bytes of double SHA-256)
                byte[] checksum = com.aixwallet.crypto.skycoin.ChecksumUtils.calculateChecksum(versionPrefixed);

                // Combine version + ripemd160 + checksum
                byte[] addressBytes = new byte[versionPrefixed.length + checksum.length];
                System.arraycopy(versionPrefixed, 0, addressBytes, 0, versionPrefixed.length);
                System.arraycopy(checksum, 0, addressBytes, versionPrefixed.length, checksum.length);

                // Base58 encode the result
                String address = com.aixwallet.crypto.skycoin.Base58.encode(addressBytes);

                if (address.equals(expectedAddress)) {
                    System.out.printf("SUCCESS! Found correct version byte: 0x%02x (%d)\n", versionByte, versionByte & 0xFF);
                    System.out.println("Address: " + address);
                    return; // Found the correct version byte
                }
            }

            System.out.println("No matching version byte found among 0-255 range.");
        } catch (Exception e) {
            System.err.println("Error during version byte search: " + e.getMessage());
            e.printStackTrace();
        }
    }
}