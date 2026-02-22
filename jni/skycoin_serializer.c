#include <stdint.h>
#include <stdlib.h>
#include <string.h>
#include <jni.h>

// ============== SHA256 Implementation ==============
static const uint32_t K[64] = {
    0x428a2f98,0x71374491,0xb5c0fbcf,0xe9b5dba5,0x3956c25b,0x59f111f1,0x923f82a4,0xab1c5ed5,
    0xd807aa98,0x12835b01,0x243185be,0x550c7dc3,0x72be5d74,0x80deb1fe,0x9bdc06a7,0xc19bf174,
    0xe49b69c1,0xefbe4786,0x0fc19dc6,0x240ca1cc,0x2de92c6f,0x4a7484aa,0x5cb0a9dc,0x76f988da,
    0x983e5152,0xa831c66d,0xb00327c8,0xbf597fc7,0xc6e00bf3,0xd5a79147,0x06ca6351,0x14292967,
    0x27b70a85,0x2e1b2138,0x4d2c6dfc,0x53380d13,0x650a7354,0x766a0abb,0x81c2c92e,0x92722c85,
    0xa2bfe8a1,0xa81a664b,0xc24b8b70,0xc76c51a3,0xd192e819,0xd6990624,0xf40e3585,0x106aa070,
    0x19a4c116,0x1e376c08,0x2748774c,0x34b0bcb5,0x391c0cb3,0x4ed8aa4a,0x5b9cca4f,0x682e6ff3,
    0x748f82ee,0x78a5636f,0x84c87814,0x8cc70208,0x90befffa,0xa4506ceb,0xbef9a3f7,0xc67178f2
};

#define ROTR(x,n) (((x)>>(n))|((x)<<(32-(n))))
#define CH(x,y,z) (((x)&(y))^(~(x)&(z)))
#define MAJ(x,y,z) (((x)&(y))^((x)&(z))^((y)&(z)))
#define EP0(x) (ROTR(x,2)^ROTR(x,13)^ROTR(x,22))
#define EP1(x) (ROTR(x,6)^ROTR(x,11)^ROTR(x,25))
#define SIG0(x) (ROTR(x,7)^ROTR(x,18)^((x)>>3))
#define SIG1(x) (ROTR(x,17)^ROTR(x,19)^((x)>>10))

static void sha256_transform(uint32_t *state, const uint8_t *data) {
    uint32_t W[64], a, b, c, d, e, f, g, h, t1, t2;
    int i;
    for (i = 0; i < 16; i++)
        W[i] = ((uint32_t)data[i*4]<<24) | ((uint32_t)data[i*4+1]<<16) | ((uint32_t)data[i*4+2]<<8) | data[i*4+3];
    for (i = 16; i < 64; i++)
        W[i] = SIG1(W[i-2]) + W[i-7] + SIG0(W[i-15]) + W[i-16];
    a=state[0]; b=state[1]; c=state[2]; d=state[3]; e=state[4]; f=state[5]; g=state[6]; h=state[7];
    for (i = 0; i < 64; i++) {
        t1 = h + EP1(e) + CH(e,f,g) + K[i] + W[i];
        t2 = EP0(a) + MAJ(a,b,c);
        h=g; g=f; f=e; e=d+t1; d=c; c=b; b=a; a=t1+t2;
    }
    state[0]+=a; state[1]+=b; state[2]+=c; state[3]+=d; state[4]+=e; state[5]+=f; state[6]+=g; state[7]+=h;
}

static void sha256(const uint8_t *data, size_t len, uint8_t *hash) {
    uint32_t state[8] = {0x6a09e667,0xbb67ae85,0x3c6ef372,0xa54ff53a,0x510e527f,0x9b05688c,0x1f83d9ab,0x5be0cd19};
    uint8_t buf[64];
    size_t i;
    int j;
    for (i = 0; i + 64 <= len; i += 64)
        sha256_transform(state, data + i);
    memset(buf, 0, 64);
    memcpy(buf, data + i, len - i);
    buf[len - i] = 0x80;
    if (len - i >= 56) { sha256_transform(state, buf); memset(buf, 0, 64); }
    uint64_t bitlen = len * 8;
    for (j = 0; j < 8; j++) buf[63-j] = (uint8_t)(bitlen >> (j*8));
    sha256_transform(state, buf);
    for (j = 0; j < 8; j++) {
        hash[j*4] = (uint8_t)(state[j]>>24);
        hash[j*4+1] = (uint8_t)(state[j]>>16);
        hash[j*4+2] = (uint8_t)(state[j]>>8);
        hash[j*4+3] = (uint8_t)state[j];
    }
}

// ============== Base58 ==============
static const char *B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";

static int base58_decode(const char *in, uint8_t *out) {
    int len = (int)strlen(in), zc = 0, i, j;
    int c;
    while (zc < len && in[zc] == '1') zc++;
    uint8_t buf[256] = {0};
    j = 255;
    for (i = 0; i < len; i++) {
        const char *p = strchr(B58, in[i]);
        if (!p) return -1;
        c = (int)(p - B58);
        int carry = c;
        int k;
        for (k = 255; k >= 0; k--) {
            carry += 58 * buf[k];
            buf[k] = carry & 0xff;
            carry >>= 8;
        }
    }
    j = 0;
    while (j < 256 && buf[j] == 0) j++;
    if (zc + (256 - j) > 64) return -1;
    memset(out, 0, zc);
    memcpy(out + zc, buf + j, 256 - j);
    return zc + (256 - j);
}

// ============== Helpers ==============
static int hex_to_bytes(const char *hex, uint8_t *out) {
    int len = (int)strlen(hex), i;
    if (len % 2) return -1;
    for (i = 0; i < len/2; i++) {
        int h = hex[i*2], l = hex[i*2+1];
        h = h>='a'?h-'a'+10:h>='A'?h-'A'+10:h-'0';
        l = l>='a'?l-'a'+10:l>='A'?l-'A'+10:l-'0';
        if (h<0||h>15||l<0||l>15) return -1;
        out[i] = (uint8_t)((h<<4)|l);
    }
    return len/2;
}

static void bytes_to_hex(const uint8_t *bytes, int len, char *out) {
    const char *hex = "0123456789abcdef";
    int i;
    for (i = 0; i < len; i++) {
        out[i*2] = hex[bytes[i]>>4];
        out[i*2+1] = hex[bytes[i]&0xf];
    }
    out[len*2] = 0;
}

static void write_le32(uint32_t v, uint8_t *p) { p[0]=(uint8_t)v; p[1]=(uint8_t)(v>>8); p[2]=(uint8_t)(v>>16); p[3]=(uint8_t)(v>>24); }
static void write_le64(uint64_t v, uint8_t *p) { int i; for(i=0;i<8;i++) p[i]=(uint8_t)(v>>(i*8)); }

// ============== JNI Functions ==============

JNIEXPORT jstring JNICALL
Java_com_aixwallet_crypto_skycoin_CSkycoinSerializer_sha256(
    JNIEnv *env, jobject thiz,
    jstring dataHex
) {
    const char *dataStr = (*env)->GetStringUTFChars(env, dataHex, NULL);
    uint8_t data[256], hash[32];
    int len = hex_to_bytes(dataStr, data);
    if (len < 0) {
        (*env)->ReleaseStringUTFChars(env, dataHex, dataStr);
        return (*env)->NewStringUTF(env, "");
    }
    sha256(data, len, hash);
    char result[65];
    bytes_to_hex(hash, 32, result);
    (*env)->ReleaseStringUTFChars(env, dataHex, dataStr);
    return (*env)->NewStringUTF(env, result);
}

JNIEXPORT jstring JNICALL
Java_com_aixwallet_crypto_skycoin_CSkycoinSerializer_hashInner(
    JNIEnv *env, jobject thiz,
    jstring inputsHex,
    jstring outputsHex
) {
    const char *inStr = (*env)->GetStringUTFChars(env, inputsHex, NULL);
    const char *outStr = (*env)->GetStringUTFChars(env, outputsHex, NULL);

    uint8_t inputs[256], outputs[256];
    int inLen = hex_to_bytes(inStr, inputs);
    int outLen = hex_to_bytes(outStr, outputs);

    if (inLen < 0 || outLen < 0) {
        (*env)->ReleaseStringUTFChars(env, inputsHex, inStr);
        (*env)->ReleaseStringUTFChars(env, outputsHex, outStr);
        return (*env)->NewStringUTF(env, "");
    }

    uint8_t combined[512], hash[32];
    memcpy(combined, inputs, inLen);
    memcpy(combined + inLen, outputs, outLen);
    sha256(combined, inLen + outLen, hash);

    char result[65];
    bytes_to_hex(hash, 32, result);

    (*env)->ReleaseStringUTFChars(env, inputsHex, inStr);
    (*env)->ReleaseStringUTFChars(env, outputsHex, outStr);
    return (*env)->NewStringUTF(env, result);
}

JNIEXPORT jstring JNICALL
Java_com_aixwallet_crypto_skycoin_CSkycoinSerializer_serializeInputs(
    JNIEnv *env, jobject thiz,
    jstring inputHashHex
) {
    const char *inputStr = (*env)->GetStringUTFChars(env, inputHashHex, NULL);
    uint8_t inputHash[32];
    if (hex_to_bytes(inputStr, inputHash) != 32) {
        (*env)->ReleaseStringUTFChars(env, inputHashHex, inputStr);
        return (*env)->NewStringUTF(env, "");
    }

    uint8_t result[36];
    write_le32(1, result);
    memcpy(result + 4, inputHash, 32);

    char hex[73];
    bytes_to_hex(result, 36, hex);

    (*env)->ReleaseStringUTFChars(env, inputHashHex, inputStr);
    return (*env)->NewStringUTF(env, hex);
}

JNIEXPORT jstring JNICALL
Java_com_aixwallet_crypto_skycoin_CSkycoinSerializer_serializeOutputs(
    JNIEnv *env, jobject thiz,
    jstring address,
    jlong coins,
    jlong hours
) {
    const char *addrStr = (*env)->GetStringUTFChars(env, address, NULL);
    uint8_t addr[25];
    if (base58_decode(addrStr, addr) != 25) {
        (*env)->ReleaseStringUTFChars(env, address, addrStr);
        return (*env)->NewStringUTF(env, "");
    }

    // Base58解码后: [Key(20) | Version(1) | Checksum(4)]
    // Go序列化格式: [Version(1) | Key(20)]
    uint8_t result[45];
    int pos = 0;
    write_le32(1, result + pos); pos += 4;
    
    // Version (1 byte) - from addr[20]
    result[pos++] = addr[20];
    // Key (20 bytes) - from addr[0:20]
    memcpy(result + pos, addr, 20); pos += 20;
    
    write_le64((uint64_t)coins, result + pos); pos += 8;
    write_le64((uint64_t)hours, result + pos); pos += 8;

    char hex[99];
    bytes_to_hex(result, pos, hex);

    (*env)->ReleaseStringUTFChars(env, address, addrStr);
    return (*env)->NewStringUTF(env, hex);
}

// 支持多个 outputs (用于找零)
// addresses: "addr1,addr2,..." 逗号分隔
// coinsArr: "coins1,coins2,..." 逗号分隔
// hoursArr: "hours1,hours,..." 逗号分隔
JNIEXPORT jstring JNICALL
Java_com_aixwallet_crypto_skycoin_CSkycoinSerializer_serializeMultipleOutputs(
    JNIEnv *env, jobject thiz,
    jstring addresses,
    jstring coinsArr,
    jstring hoursArr
) {
    const char *addrStr = (*env)->GetStringUTFChars(env, addresses, NULL);
    const char *coinsStr = (*env)->GetStringUTFChars(env, coinsArr, NULL);
    const char *hoursStr = (*env)->GetStringUTFChars(env, hoursArr, NULL);

    // 解析地址
    char addrs[16][128];
    int addrCount = 0;
    const char *p = addrStr;
    while (*p && addrCount < 16) {
        int i = 0;
        while (*p && *p != ',' && i < 127) {
            addrs[addrCount][i++] = *p++;
        }
        addrs[addrCount][i] = '\0';
        if (*p == ',') p++;
        addrCount++;
    }

    // 解析 coins
    uint64_t coins[16];
    int coinCount = 0;
    p = coinsStr;
    while (*p && coinCount < 16) {
        coins[coinCount] = 0;
        while (*p && *p != ',') {
            coins[coinCount] = coins[coinCount] * 10 + (*p - '0');
            p++;
        }
        if (*p == ',') p++;
        coinCount++;
    }

    // 解析 hours
    uint64_t hours[16];
    int hourCount = 0;
    p = hoursStr;
    while (*p && hourCount < 16) {
        hours[hourCount] = 0;
        while (*p && *p != ',') {
            hours[hourCount] = hours[hourCount] * 10 + (*p - '0');
            p++;
        }
        if (*p == ',') p++;
        hourCount++;
    }

    if (addrCount != coinCount || addrCount != hourCount) {
        (*env)->ReleaseStringUTFChars(env, addresses, addrStr);
        (*env)->ReleaseStringUTFChars(env, coinsArr, coinsStr);
        (*env)->ReleaseStringUTFChars(env, hoursArr, hoursStr);
        return (*env)->NewStringUTF(env, "");
    }

    // 序列化
    uint8_t result[1024];
    int pos = 0;
    write_le32(addrCount, result + pos); pos += 4;

    for (int i = 0; i < addrCount; i++) {
        uint8_t addr[25];
        if (base58_decode(addrs[i], addr) != 25) {
            (*env)->ReleaseStringUTFChars(env, addresses, addrStr);
            (*env)->ReleaseStringUTFChars(env, coinsArr, coinsStr);
            (*env)->ReleaseStringUTFChars(env, hoursArr, hoursStr);
            return (*env)->NewStringUTF(env, "");
        }
        // Version(1) + Key(20)
        result[pos++] = addr[20];
        memcpy(result + pos, addr, 20); pos += 20;
        write_le64(coins[i], result + pos); pos += 8;
        write_le64(hours[i], result + pos); pos += 8;
    }

    char hex[2048];
    bytes_to_hex(result, pos, hex);

    (*env)->ReleaseStringUTFChars(env, addresses, addrStr);
    (*env)->ReleaseStringUTFChars(env, coinsArr, coinsStr);
    (*env)->ReleaseStringUTFChars(env, hoursArr, hoursStr);
    return (*env)->NewStringUTF(env, hex);
}

JNIEXPORT jstring JNICALL
Java_com_aixwallet_crypto_skycoin_CSkycoinSerializer_serializeTransaction(
    JNIEnv *env, jobject thiz,
    jstring innerHashHex,
    jstring signatureHex,
    jstring inputHashHex,
    jstring toAddress,
    jlong coins,
    jlong hours
) {
    const char *innerHashStr = (*env)->GetStringUTFChars(env, innerHashHex, NULL);
    const char *sigStr = (*env)->GetStringUTFChars(env, signatureHex, NULL);
    const char *inputStr = (*env)->GetStringUTFChars(env, inputHashHex, NULL);
    const char *addrStr = (*env)->GetStringUTFChars(env, toAddress, NULL);

    uint8_t innerHash[32], sig[65], inputHash[32], addr[25];
    if (hex_to_bytes(innerHashStr, innerHash) != 32 ||
        hex_to_bytes(sigStr, sig) != 65 ||
        hex_to_bytes(inputStr, inputHash) != 32 ||
        base58_decode(addrStr, addr) != 25) {
        (*env)->ReleaseStringUTFChars(env, innerHashHex, innerHashStr);
        (*env)->ReleaseStringUTFChars(env, signatureHex, sigStr);
        (*env)->ReleaseStringUTFChars(env, inputHashHex, inputStr);
        (*env)->ReleaseStringUTFChars(env, toAddress, addrStr);
        return (*env)->NewStringUTF(env, "");
    }

    uint8_t tx[256];
    int pos = 0;

    pos += 4;  // Length placeholder
    tx[pos++] = 0;  // Type
    memcpy(tx + pos, innerHash, 32); pos += 32;
    write_le32(1, tx + pos); pos += 4;  // Sigs count
    memcpy(tx + pos, sig, 65); pos += 65;
    write_le32(1, tx + pos); pos += 4;  // Inputs count
    memcpy(tx + pos, inputHash, 32); pos += 32;
    write_le32(1, tx + pos); pos += 4;  // Outputs count
    
    // Address: [Key(20) | Version(1) | Checksum(4)] -> [Version(1) | Key(20)]
    tx[pos++] = addr[20];  // Version
    memcpy(tx + pos, addr, 20); pos += 20;  // Key
    
    write_le64((uint64_t)coins, tx + pos); pos += 8;
    write_le64((uint64_t)hours, tx + pos); pos += 8;

    write_le32(pos, tx);  // Write length at start

    char result[512];
    bytes_to_hex(tx, pos, result);

    (*env)->ReleaseStringUTFChars(env, innerHashHex, innerHashStr);
    (*env)->ReleaseStringUTFChars(env, signatureHex, sigStr);
    (*env)->ReleaseStringUTFChars(env, inputHashHex, inputStr);
    (*env)->ReleaseStringUTFChars(env, toAddress, addrStr);

    return (*env)->NewStringUTF(env, result);
}

// JNI functions for SkycoinTransaction class

JNIEXPORT jstring JNICALL
Java_com_aixwallet_crypto_skycoin_SkycoinTransaction_nativeSerializeInputs(
    JNIEnv *env, jobject thiz,
    jstring inputHashHex
) {
    const char *inputStr = (*env)->GetStringUTFChars(env, inputHashHex, NULL);
    uint8_t inputHash[32];
    if (hex_to_bytes(inputStr, inputHash) != 32) {
        (*env)->ReleaseStringUTFChars(env, inputHashHex, inputStr);
        return (*env)->NewStringUTF(env, "");
    }

    uint8_t result[36];
    write_le32(1, result);
    memcpy(result + 4, inputHash, 32);

    char hex[73];
    bytes_to_hex(result, 36, hex);

    (*env)->ReleaseStringUTFChars(env, inputHashHex, inputStr);
    return (*env)->NewStringUTF(env, hex);
}

JNIEXPORT jstring JNICALL
Java_com_aixwallet_crypto_skycoin_SkycoinTransaction_nativeSerializeOutputs(
    JNIEnv *env, jobject thiz,
    jstring addresses,
    jstring coinsArr,
    jstring hoursArr
) {
    const char *addrStr = (*env)->GetStringUTFChars(env, addresses, NULL);
    const char *coinsStr = (*env)->GetStringUTFChars(env, coinsArr, NULL);
    const char *hoursStr = (*env)->GetStringUTFChars(env, hoursArr, NULL);

    // Parse addresses
    char addrs[16][128];
    int addrCount = 0;
    const char *p = addrStr;
    while (*p && addrCount < 16) {
        int i = 0;
        while (*p && *p != ',' && i < 127) {
            addrs[addrCount][i++] = *p++;
        }
        addrs[addrCount][i] = '\0';
        if (*p == ',') p++;
        addrCount++;
    }

    // Parse coins
    uint64_t coins[16];
    int coinCount = 0;
    p = coinsStr;
    while (*p && coinCount < 16) {
        coins[coinCount] = 0;
        while (*p && *p != ',') {
            coins[coinCount] = coins[coinCount] * 10 + (*p - '0');
            p++;
        }
        if (*p == ',') p++;
        coinCount++;
    }

    // Parse hours
    uint64_t hours[16];
    int hourCount = 0;
    p = hoursStr;
    while (*p && hourCount < 16) {
        hours[hourCount] = 0;
        while (*p && *p != ',') {
            hours[hourCount] = hours[hourCount] * 10 + (*p - '0');
            p++;
        }
        if (*p == ',') p++;
        hourCount++;
    }

    if (addrCount != coinCount || addrCount != hourCount) {
        (*env)->ReleaseStringUTFChars(env, addresses, addrStr);
        (*env)->ReleaseStringUTFChars(env, coinsArr, coinsStr);
        (*env)->ReleaseStringUTFChars(env, hoursArr, hoursStr);
        return (*env)->NewStringUTF(env, "");
    }

    // Serialize
    uint8_t result[1024];
    int pos = 0;
    write_le32(addrCount, result + pos); pos += 4;

    for (int i = 0; i < addrCount; i++) {
        uint8_t addr[25];
        if (base58_decode(addrs[i], addr) != 25) {
            (*env)->ReleaseStringUTFChars(env, addresses, addrStr);
            (*env)->ReleaseStringUTFChars(env, coinsArr, coinsStr);
            (*env)->ReleaseStringUTFChars(env, hoursArr, hoursStr);
            return (*env)->NewStringUTF(env, "");
        }
        // Version(1) + Key(20)
        result[pos++] = addr[20];
        memcpy(result + pos, addr, 20); pos += 20;
        write_le64(coins[i], result + pos); pos += 8;
        write_le64(hours[i], result + pos); pos += 8;
    }

    char hex[2048];
    bytes_to_hex(result, pos, hex);

    (*env)->ReleaseStringUTFChars(env, addresses, addrStr);
    (*env)->ReleaseStringUTFChars(env, coinsArr, coinsStr);
    (*env)->ReleaseStringUTFChars(env, hoursArr, hoursStr);
    return (*env)->NewStringUTF(env, hex);
}

JNIEXPORT jstring JNICALL
Java_com_aixwallet_crypto_skycoin_SkycoinTransaction_nativeHashInner(
    JNIEnv *env, jobject thiz,
    jstring inputsHex,
    jstring outputsHex
) {
    const char *inStr = (*env)->GetStringUTFChars(env, inputsHex, NULL);
    const char *outStr = (*env)->GetStringUTFChars(env, outputsHex, NULL);

    uint8_t inputs[256], outputs[512];
    int inLen = hex_to_bytes(inStr, inputs);
    int outLen = hex_to_bytes(outStr, outputs);

    if (inLen < 0 || outLen < 0) {
        (*env)->ReleaseStringUTFChars(env, inputsHex, inStr);
        (*env)->ReleaseStringUTFChars(env, outputsHex, outStr);
        return (*env)->NewStringUTF(env, "");
    }

    uint8_t combined[768], hash[32];
    memcpy(combined, inputs, inLen);
    memcpy(combined + inLen, outputs, outLen);
    sha256(combined, inLen + outLen, hash);

    char result[65];
    bytes_to_hex(hash, 32, result);

    (*env)->ReleaseStringUTFChars(env, inputsHex, inStr);
    (*env)->ReleaseStringUTFChars(env, outputsHex, outStr);
    return (*env)->NewStringUTF(env, result);
}
