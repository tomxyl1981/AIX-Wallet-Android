# AIX Wallet Android Code Review - Comprehensive Analysis

**Review Date:** 2026-01-27
**Reviewer:** Code Debugger Lead
**Codebase Version:** AIX-Wallet-Android-2026-1-26
**Project Size:** ~78MB, ~3,882 lines of Java code across 28 source files

---

## Executive Summary

This is a cryptocurrency wallet application for the AIX token based on the Skycoin blockchain. The codebase shows significant security vulnerabilities, architectural issues, and coding anti-patterns that require immediate attention before production deployment.

**CRITICAL ISSUES FOUND: 8**
**HIGH PRIORITY ISSUES: 15**
**MEDIUM PRIORITY ISSUES: 12**
**LOW PRIORITY ISSUES: 9**

---

## 1. CRITICAL SECURITY VULNERABILITIES

### 1.1 Hardcoded Password in Private Key Decryption
**File:** `Wallet.java:231-237`

**Issue:** The `getPrivateKeyRevealed()` method uses a hardcoded default password, allowing anyone to decrypt the private key without knowing the actual password.

```java
public String getPrivateKeyRevealed() {
    try {
        String password = "default_password";  // CRITICAL: Hardcoded password!
        String decrypted = CryptoUtils.decrypt(privateKey, password, CryptoUtils.generateIv());
        return decrypted;
    } catch (Exception e) {
        return "Error decrypting private key";
    }
}
```

**Impact:** Anyone with access to the app can view the decrypted private key by calling this method.

**Fix:** Remove this method entirely or store the private key in plain text (still insecure, but better than this).

---

### 1.2 Weak AES Algorithm (Wrong PBKDF2 Key Derivation)
**File:** `CryptoUtils.java:14-16`

**Issue:** Uses PBKDF2WithHmacSHA256 with only 10,000 iterations and 256-bit key, which is insufficient for cryptocurrency wallet encryption.

```java
private static final String SECRET_KEY_ALGORITHM = "PBKDF2WithHmacSHA256";
private static final int DERIVATION_ITERATIONS = 10000;
private static final int KEY_LENGTH = 256;
```

**Impact:** The encryption can be brute-forced or attacked using GPU/ASIC hardware. Modern standards recommend 100,000+ iterations and 512-bit keys for cryptocurrency wallets.

**Fix:** Increase iterations to at least 100,000 and key length to 512 bits.

---

### 1.3 No Key Derivation Salt
**File:** `CryptoUtils.java:28-33`

**Issue:** The `deriveKey` method accepts a salt but doesn't verify it's properly random. The salt should be stored with the encrypted data.

```java
public static SecretKey deriveKey(String password, byte[] salt) throws Exception {
    KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, DERIVATION_ITERATIONS, KEY_LENGTH);
    // ...
}
```

**Impact:** Without a unique salt for each encryption, identical passwords produce identical keys, making dictionary attacks easier.

**Fix:** Generate a new random salt for each encryption and store it (preferably 128 bits) alongside the encrypted data.

---

### 1.4 Cleartext HTTP Traffic Allowed
**File:** `network_security_config.xml`

**Issue:** Allows cleartext HTTP traffic to `104.129.182.5:6789`, exposing all network communication to man-in-the-middle attacks.

```xml
<domain-config cleartextTrafficPermitted="true">
    <domain includeSubdomains="true">104.129.182.5</domain>
</domain-config>
```

**Impact:** Passwords, private keys, and all sensitive data can be intercepted.

**Fix:** Use HTTPS only. If HTTP is required for a specific legacy service, implement certificate pinning.

---

### 1.5 Insecure WebView Configuration
**Files:** `DexFragment.java:28-37`, `DiscoveryFragment.java:34-43`

**Issue:** WebViews have excessive permissions enabled, allowing arbitrary file access and JavaScript execution without proper sandboxing.

```java
webSettings.setJavaScriptEnabled(true);
webSettings.setAllowContentAccess(true);
webSettings.setAllowFileAccess(true);  // DANGEROUS!
webSettings.setDomStorageEnabled(true);
```

**Impact:** Can lead to XSS attacks, local file theft, and arbitrary code execution.

**Fix:** Use `setAllowFileAccess(false)` and implement proper WebView security hardening with `setAllowContentAccess(false)`.

---

### 1.6 Default Encryption IV Generated Without Storage
**File:** `Wallet.java:28,49`

**Issue:** A new random IV is generated for each encryption, but the IV is not stored with the encrypted data. This breaks the AES-256-CBC encryption standard.

```java
String encryptedSeed = CryptoUtils.encrypt(mnemonic, password, CryptoUtils.generateIv());
```

**Impact:** The encrypted data cannot be decrypted because the IV is lost.

**Fix:** Store the IV (first 16 bytes) with the encrypted data or use AES-GCM which includes authenticated encryption.

---

### 1.7 Mismatch Between Encryption Password and Decryption Password
**File:** `Wallet.java:232`

**Issue:** The method claims to decrypt using the password that was used during encryption, but hardcodes "default_password" instead.

**Impact:** Users cannot decrypt their own private keys.

**Fix:** Remove the hardcoded password or prompt for password when decrypting.

---

### 1.8 Transaction Data Serialization Insecure
**File:** `WalletManager.java:66-93`

**Issue:** Uses manual JSON string building with `escapeJson()` method which has insufficient escaping and can lead to JSON injection attacks.

```java
private String walletToJson(Wallet wallet) {
    StringBuilder json = new StringBuilder();
    json.append("{");
    json.append("\"address\":\"").append(escapeJson(wallet.getAddress())).append("\",");
    // ...
}
```

**Impact:** Potential injection attacks when parsing JSON from external sources.

**Fix:** Use Gson or Jackson with proper validation instead of manual JSON serialization.

---

## 2. HIGH PRIORITY SECURITY ISSUES

### 2.1 Transaction Status Strings Not Sanitized
**File:** `Transaction.java:73-83`

**Issue:** Status strings are compared directly without validation, allowing any status value.

```java
public boolean isConfirmed() {
    return "confirmed".equals(status);
}
```

**Fix:** Validate status against a whitelist of allowed values.

---

### 2.2 Memory Exposure of Private Key in Intent
**File:** `WalletDetailActivity.java:94`

**Issue:** Passes the decrypted private key directly to Intent for clipboard copying.

```java
btnCopyPrivateKey.setOnClickListener(v -> copyToClipboard(wallet.getPrivateKeyRevealed(), "Private Key"));
```

**Impact:** Private key exists in memory in plain text temporarily during copy operation.

**Fix:** Never store or display private keys in memory longer than necessary.

---

### 2.3 Insufficient Password Strength Validation
**File:** `ImportWalletActivity.java:80-82`, `WalletFragment.java:91-94`

**Issue:** Only checks minimum 6 characters, no complexity requirements.

```java
if (password.length() < 6) {
    Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
    return false;
}
```

**Fix:** Implement password strength validation with entropy requirements (minimum 12 characters, mix of upper/lower/digits/symbols).

---

### 2.4 No Biometric Authentication
**Issue:** The app doesn't implement any biometric authentication for unlocking the wallet.

**Fix:** Implement Android BiometricPrompt API to require biometric authentication before viewing sensitive data.

---

### 2.5 Clipboard Not Protected
**Issue:** No confirmation dialog or secure clipboard handling when copying sensitive data.

**Impact:** Clipboard history can contain sensitive wallet data for minutes to hours.

**Fix:** Implement clipboard notifications and automatic clearing after brief periods.

---

### 2.6 No Secure File Storage
**Issue:** Wallet data stored in SharedPreferences with MODE_PRIVATE, which is still vulnerable to root attacks.

**File:** `WalletManager.java:16`

**Impact:** Rooted devices can easily read SharedPreferences files.

**Fix:** Use Android Keystore or EncryptedSharedPreferences for storing encrypted keys.

---

### 2.7 WebView URL Interception Not Robust
**File:** `DiscoveryFragment.java:47-51`

**Issue:** `shouldOverrideUrlLoading` always returns true, potentially allowing all URLs.

**Impact:** May lead to malicious URL loading.

**Fix:** Implement strict URL whitelisting and domain validation.

---

### 2.8 No Rate Limiting on Network Requests
**File:** `AixApiClient.java:21-26`

**Issue:** No rate limiting on API requests.

**Impact:** Can be exploited for Denial of Service.

**Fix:** Implement rate limiting using OkHttp Interceptors.

---

### 2.9 Excessive OkHttp Logging Level
**File:** `AixApiClient.java:19`

**Issue:** Logging level is set to BODY, which logs entire request/response including sensitive data.

```java
HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
logging.setLevel(HttpLoggingInterceptor.Level.BODY);
```

**Impact:** Sensitive data logged to console/logs.

**Fix:** Set logging level to NONE in production or use debug-only logging.

---

### 2.10 No Request/Response Signing
**Issue:** No cryptographic signing of API requests to prevent tampering.

**Fix:** Implement request signing with HMAC-SHA256.

---

### 2.11 WebView Resource Loading Not Restricted
**File:** `DexFragment.java:47`

**Issue:** Loads arbitrary HTML from assets without any validation or CSP.

**Fix:** Implement Content Security Policy in WebView.

---

### 2.12 Potential Memory Leak in WebView
**File:** `DiscoveryFragment.java:73-74`

**Issue:** Calls `webView.destroy()` in onDestroy without properly cleaning up resources.

**Fix:** Implement proper WebView cleanup pattern with onPause/onStop.

---

### 2.13 No Secure Delete of Sensitive Data
**Issue:** No secure deletion of wallet data when clearing.

**File:** `WalletManager.java:215-218`

**Impact:** Deleted data may be recoverable.

**Fix:** Implement cryptographic wiping of stored data.

---

### 2.14 No Transaction Verification
**Issue:** Transactions are stored locally without verification against blockchain.

**Fix:** Implement transaction verification against blockchain API.

---

### 2.15 Improper Error Handling in Network Calls
**File:** `WalletFragment.java:157-213`

**Issue:** Network errors don't properly distinguish between transient and permanent failures.

**Fix:** Implement retry logic with exponential backoff for transient failures.

---

## 3. MEDIUM PRIORITY CODE QUALITY ISSUES

### 3.1 Duplicate Code
**File:** `MainActivity.java:43,46`

**Issue:** Wallet manager initialized twice.

```java
walletManager = new WalletManager(this);  // Line 43
walletManager = new WalletManager(this);  // Line 46 - DUPLICATE
```

**Fix:** Remove the duplicate initialization.

---

### 3.2 Duplicate SharedPreferences Key Constants
**File:** `AIXWalletApplication.java:15`, `LanguageSettingsActivity.java:20`

**Issue:** Same constant defined in multiple files.

**Fix:** Extract to a constants class or shared resource.

---

### 3.3 Unused Imports
**File:** `Transaction.java:5,6`

**Issue:** Unused imports `org.json.JSONException` and `org.json.JSONObject`.

---

### 3.4 Method Length Too Long
**File:** `WalletManager.java:95-185`

**Issue:** `jsonToWallet()` method is 90 lines long, violates Single Responsibility Principle.

**Fix:** Break into smaller helper methods.

---

### 3.5 Magic Numbers
**File:** `SplashActivity.java:22`

**Issue:** Hardcoded delay value without explanation.

```java
private static final long AUTO_ADVANCE_DELAY = 3000;  // 3 seconds - unclear why 3
```

**Fix:** Add constant explanation or use named constants.

---

### 3.6 Potential NPE in Fragment References
**File:** `WalletFragment.java:84-86`

**Issue:** Cast check doesn't prevent NullPointerException if getActivity() returns null.

```java
if (getActivity() instanceof MainActivity) {
    walletManager = ((MainActivity) getActivity()).getWalletManager();
}
```

**Fix:** Add null check for getActivity().

---

### 3.7 No Null Checks for Wallet Data
**File:** `WalletFragment.java:116`

**Issue:** No null check before calling methods on `currentWallet`.

```java
Wallet wallet = walletManager.getCurrentWallet();
updateWallet(wallet);
```

**Fix:** Add null check.

---

### 3.8 Inconsistent Error Handling
**File:** `WalletManager.java:46-57`

**Issue:** Some methods return null or throw exceptions inconsistently.

**Fix:** Establish consistent error handling strategy.

---

### 3.9 Poor Code Documentation
**Issue:** Many methods lack JavaDoc comments explaining parameters, return values, and exceptions.

**Fix:** Add comprehensive JavaDoc documentation.

---

### 3.10 Untested Code
**Issue:** No unit tests found for core crypto or wallet operations.

**Fix:** Implement comprehensive test suite with 80%+ code coverage.

---

### 3.11 Inconsistent Naming Conventions
**File:** `WalletManager.java`

**Issue:** Some methods use `setHasWallet()`, `setCurrentWallet()`, others use `saveWallet()`.

**Fix:** Follow consistent naming pattern.

---

### 3.12 Resource Not Released in Error Case
**File:** `WalletFragment.java:212`

**Issue:** Response not closed on non-success path.

```java
response.close();  // Only called after successful response check
```

**Fix:** Close response in finally block.

---

### 3.13 Hardcoded API URL
**File:** `WalletFragment.java:152`

**Issue:** API URL hardcoded in UI code.

```java
.url("http://104.129.182.5:6789/getSupportedCoins")
```

**Fix:** Move to configuration file or constants class.

---

### 3.14 No Timeout for Local API Call
**Issue:** HTTP request to 104.129.182.5 has no timeout specified.

**Fix:** Set appropriate timeout (suggest 10 seconds).

---

### 3.15 Suspicious Domain
**Issue:** API at `104.129.182.5` is an IP address, not a domain.

**Impact:** Difficult to verify SSL certificate and domain ownership.

**Fix:** Use proper domain with HTTPS.

---

## 4. LOW PRIORITY ISSUES

### 4.1 Unnecessary Use of StringBuilder for Simple Strings
**File:** `WalletManager.java:67-91`

**Issue:** Manual string concatenation for JSON can be replaced with Gson/Jackson.

---

### 4.2 Android Deprecated API Usage
**Issue:** Using `runOnUiThread` with Lambda should use `requireActivity().runOnUiThread`.

---

### 4.3 Inconsistent Layout Inflation
**Issue:** Some activities use ViewBinding, others use findViewById.

---

### 4.4 No ProGuard Rule for Serializable
**File:** `Wallet.java:9`

**Issue:** Implements Serializable but no ProGuard rules to preserve it.

---

### 4.5 Temporary Test Code
**Files:** `temp_test/` directory

**Issue:** Test files present in source tree.

**Fix:** Remove or move to proper test directory.

---

### 4.6 No Crash Analytics
**Issue:** No crash reporting integration (Crashlytics, Sentry, etc.).

---

### 4.7 No Analytics
**Issue:** No usage analytics to understand user behavior.

---

### 4.8 App doesn't request Install Referrer
**Issue:** Missing install referrer tracking for proper attribution.

---

### 4.9 No Remote Configuration
**Issue:** No way to remotely configure features without app update.

---

## 5. ARCHITECTURAL ISSUES

### 5.1 Lack of Dependency Injection
**Issue:** No dependency injection framework (Hilt, Dagger, etc.).

**Impact:** Tight coupling, difficult testing, code duplication.

**Fix:** Implement Hilt for dependency management.

---

### 5.2 No Repository Pattern
**Issue:** Data access logic scattered across Activities/Fragments.

**Files:** `WalletFragment.java`, `WalletDetailActivity.java`

**Fix:** Implement Repository pattern for data access.

---

### 5.3 ViewModel Not Used for UI State
**Issue:** Fragments manage their own UI state directly.

**Fix:** Use MVVM pattern with ViewModels.

---

### 5.4 Fragment Lifecycle Issues
**Issue:** Some fragments don't properly handle lifecycle events.

**Fix:** Implement proper lifecycle observers.

---

### 5.5 No Clean Architecture
**Issue:** Business logic mixed with UI code.

**Fix:** Separate domain, data, and presentation layers.

---

### 5.6 No Interface Segregation
**Issue:** Monolithic WalletManager class doing too much.

**Fix:** Split into smaller, focused components.

---

### 5.7 No Event Bus Pattern
**Issue:** Manual broadcast receivers for language changes.

**Fix:** Use Event Bus (RxBus, LiveData) for decoupled communication.

---

### 5.8 Hardcoded Language Support
**Issue:** Only 4 languages supported.

**Fix:** Consider library-based i18n solution.

---

### 5.9 No Module Pattern
**Issue:** Single build.gradle with mixed concerns.

**Fix:** Split into feature modules.

---

## 6. BUILD AND DEPLOYMENT ISSUES

### 6.1 Minify Enabled Only in Release
**File:** `app/build.gradle:21`

**Issue:** ProGuard rules are incomplete, and minification only in release.

**Impact:** Debug builds vulnerable to reverse engineering.

**Fix:** Enable minification in debug builds for testing.

---

### 6.2 No Build Variants
**Issue:** No separate debug/release configurations.

**Fix:** Define proper build variants.

---

### 6.3 No Signing Configuration
**Issue:** No signing config for releasing.

**Fix:** Add signing config.

---

### 6.4 No Versioning Strategy
**Issue:** No semantic versioning or changelog.

**Fix:** Implement proper version management.

---

### 6.5 No CI/CD Pipeline
**Issue:** No automated build/deploy pipeline detected.

**Fix:** Implement GitHub Actions or similar CI/CD.

---

## 7. CRYPTOGRAPHIC IMPLEMENTATION ISSUES

### 7.1 RIPEMD-160 Fallback Simulation
**File:** `Wallet.java:111-123`

**Issue:** RIPEMD-160 is simulated with SHA-256 first 20 bytes instead of proper implementation.

**Impact:** Address generation is non-standard and potentially insecure.

**Fix:** Use proper RIPEMD-160 implementation or switch to Bitcoin address standard (SHA256 + RIPEMD-160).

---

### 7.2 Weak Seed Generation
**File:** `MnemonicUtils.java:1436-1444`

**Issue:** Uses Random class instead of SecureRandom.

```java
Random random = new Random();  // WEAK!
```

**Fix:** Use `new java.security.SecureRandom()`.

---

### 7.3 No Key Strengthening
**Issue:** No key strengthening function (PBKDF2 with HMAC-SHA-256 with high iterations).

---

### 7.4 No Transaction Signing Verification
**Issue:** No cryptographic verification of transaction signatures.

---

## 8. DATA SECURITY ISSUES

### 8.1 No Backup/Restore
**Issue:** No secure backup or restore functionality.

---

### 8.2 No Two-Factor Authentication
**Issue:** No 2FA for sensitive operations.

---

### 8.3 No Biometric Lock
**Issue:** No biometric lockout after inactivity.

---

### 8.4 No Panic/Immediate Wipe
**Issue:** No "panic button" to immediately wipe wallet data.

---

### 8.5 No Secure Backup Word Display
**Issue:** Mnemonic shown on screen without security.

**Fix:** Use hardware security or secure screen with delayed display.

---

## 9. UI/UX ISSUES

### 9.1 No Confirmation Dialogs
**Issue:** No confirmation for critical operations (copy private key, delete wallet).

---

### 9.2 No Loading States
**Issue:** Network operations don't show loading indicators.

---

### 9.3 No Empty States
**Issue:** Poor handling of empty data states.

---

### 9.4 No Error Messages
**Issue:** Generic error messages without details.

---

### 9.5 No Offline Mode
**Issue:** App doesn't work offline.

---

## 10. LEGAL AND COMPLIANCE ISSUES

### 10.1 Privacy Policy Link Dead
**Issue:** Privacy policy link may be invalid.

---

### 10.2 Terms of Service Link Dead
**Issue:** Terms of service link may be invalid.

---

### 10.3 No GDPR Compliance
**Issue:** No proper GDPR consent management.

---

### 10.4 No Data Retention Policy
**Issue:** No clear data retention policy for user data.

---

## 11. RECOMMENDATIONS FOR IMMEDIATE ACTION

### Priority 1 (Critical):
1. **Remove hardcoded password** from `Wallet.java:232`
2. **Fix AES encryption** - use proper IV storage and increase key iterations to 100,000+
3. **Disable cleartext traffic** - implement HTTPS only
4. **Fix WebView security** - disable file access and implement CSP

### Priority 2 (High):
1. **Add biometric authentication**
2. **Implement secure storage** using Android Keystore
3. **Add password validation**
4. **Disable OkHttp BODY logging in production**

### Priority 3 (Medium):
1. **Refactor code** - remove duplicate code
2. **Add unit tests** for cryptographic operations
3. **Implement proper MVVM architecture**
4. **Add proper error handling**

---

## 12. SECURITY CHECKLIST

- [ ] **Cryptography**: Use AES-GCM, 100k+ PBKDF2 iterations, proper IV handling, SecureRandom
- [ ] **Storage**: Use EncryptedSharedPreferences, Android Keystore
- [ ] **Network**: HTTPS only, certificate pinning, request signing
- [ ] **WebView**: Disable file access, implement CSP
- [ ] **Authentication**: Biometric auth, strong passwords
- [ ] **Memory**: No sensitive data in memory longer than needed
- [ ] **Backup**: Secure backup/restore
- [ ] **Secure Delete**: Cryptographic wiping
- [ ] **Error Handling**: No sensitive data in error logs
- [ ] **Testing**: Unit and integration tests

---

## 13. TESTING REQUIREMENTS

### Unit Tests Needed:
- Cryptographic operation tests
- Wallet creation/import tests
- Encryption/decryption tests
- Transaction verification tests

### Security Tests:
- Penetration testing for WebView vulnerabilities
- API security testing
- Memory leak testing for WebView
- Root detection testing

### Integration Tests:
- End-to-end wallet operations
- Network request/response testing
- State management testing

---

## 14. CONCLUSION

This AIX Wallet Android application has **critical security vulnerabilities** that make it unsuitable for production deployment without significant remediation. The most serious issues include:

1. **Hardcoded decryption password** - Anyone can view private keys
2. **Broken AES encryption** - IV not stored, weak key derivation
3. **Unencrypted cleartext traffic** - MITM attack vulnerability
4. **Insecure WebView configuration** - Code execution risk

The application also suffers from poor architecture, lack of testing, and inadequate security practices throughout.

**RECOMMENDATION**: Do NOT deploy this application to production. Address all Critical and High Priority issues before any production use.

---

## 15. MIGRATION ROADMAP

### Phase 1 (Week 1): Critical Fixes
- Remove hardcoded password
- Fix encryption implementation
- Disable cleartext traffic
- Fix WebView security

### Phase 2 (Week 2): High Priority
- Add biometric authentication
- Implement secure storage
- Add password validation
- Add network security

### Phase 3 (Week 3): Architecture
- Refactor codebase
- Add unit tests
- Implement MVVM
- Add dependency injection

### Phase 4 (Week 4): Testing & Hardening
- Security audit
- Penetration testing
- Performance testing
- Deploy to test environment

---

**Document prepared by:** Code Debugger Lead
**Next Review Date:** 2026-02-27 (after Phase 1 completion)
