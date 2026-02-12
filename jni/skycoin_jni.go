package main

/*
#include <jni.h>
#include <stdlib.h>
#include <string.h>

// Helper functions to convert JNI types
static inline const char* GetStringUTFChars(JNIEnv* env, jstring str) {
    return (*env)->GetStringUTFChars(env, str, NULL);
}

static inline void ReleaseStringUTFChars(JNIEnv* env, jstring str, const char* chars) {
    (*env)->ReleaseStringUTFChars(env, str, chars);
}

static inline jstring NewStringUTF(JNIEnv* env, const char* chars) {
    return (*env)->NewStringUTF(env, chars);
}
*/
import "C"
import (
	"encoding/hex"
	"strconv"
	"strings"

	"github.com/skycoin/skycoin/cipher"
	"github.com/skycoin/skycoin/cipher/encoder"
	"github.com/skycoin/skycoin/coin"
)

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_serializeTransaction
func Java_com_aixwallet_crypto_skycoin_GoCrypto_serializeTransaction(env *C.JNIEnv, thiz C.jobject, innerHash C.jstring, sigs C.jstring, inputs C.jstring, outputs C.jstring) C.jstring {
	cInnerHash := C.GetStringUTFChars(env, innerHash)
	cSigs := C.GetStringUTFChars(env, sigs)
	cInputs := C.GetStringUTFChars(env, inputs)
	cOutputs := C.GetStringUTFChars(env, outputs)

	innerHashStr := C.GoString(cInnerHash)
	sigsStr := C.GoString(cSigs)
	inputsStr := C.GoString(cInputs)
	outputsStr := C.GoString(cOutputs)

	C.ReleaseStringUTFChars(env, innerHash, cInnerHash)
	C.ReleaseStringUTFChars(env, sigs, cSigs)
	C.ReleaseStringUTFChars(env, inputs, cInputs)
	C.ReleaseStringUTFChars(env, outputs, cOutputs)

	innerHashBytes, _ := hex.DecodeString(innerHashStr)
	var innerHashArr cipher.SHA256
	copy(innerHashArr[:], innerHashBytes[:32])

	sigsHex := strings.Split(sigsStr, ",")
	sigsArr := make([]cipher.Sig, len(sigsHex))
	for i, sigHex := range sigsHex {
		sigBytes, _ := hex.DecodeString(sigHex)
		copy(sigsArr[i][:], sigBytes[:65])
	}

	inputsHex := strings.Split(inputsStr, ",")
	inputsArr := make([]cipher.SHA256, len(inputsHex))
	for i, inputHex := range inputsHex {
		inputBytes, _ := hex.DecodeString(inputHex)
		copy(inputsArr[i][:], inputBytes[:32])
	}

	outputsRaw := strings.Split(outputsStr, ";")
	outputsArr := make([]coin.TransactionOutput, len(outputsRaw))
	for i, outputRaw := range outputsRaw {
		parts := strings.Split(outputRaw, ",")
		if len(parts) != 3 {
			continue
		}
		addrBytes, _ := hex.DecodeString(parts[0])
		coins, _ := strconv.ParseUint(parts[1], 10, 64)
		hours, _ := strconv.ParseUint(parts[2], 10, 64)

		var addr cipher.Address
		if len(addrBytes) >= 21 {
			addr.Version = addrBytes[0]
			copy(addr.Key[:], addrBytes[1:21])
		}

		outputsArr[i] = coin.TransactionOutput{
			Address: addr,
			Coins:   coins,
			Hours:   hours,
		}
	}

	// Create transaction
	txn := coin.Transaction{
		Length:    0, // Will be set after first serialization
		Type:      0,
		InnerHash: innerHashArr,
		Sigs:      sigsArr,
		In:        inputsArr,
		Out:       outputsArr,
	}

	// First serialize to get actual size
	tempSerialized := encoder.Serialize(txn)
	actualSize := len(tempSerialized)

	// Now set correct Length and re-serialize
	txn.Length = uint32(actualSize)
	serialized := encoder.Serialize(txn)

	result := hex.EncodeToString(serialized)

	return C.NewStringUTF(env, C.CString(result))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_signHash
func Java_com_aixwallet_crypto_skycoin_GoCrypto_signHash(env *C.JNIEnv, thiz C.jobject, hash C.jstring, seckey C.jstring) C.jstring {
	cHash := C.GetStringUTFChars(env, hash)
	cSeckey := C.GetStringUTFChars(env, seckey)

	hashStr := C.GoString(cHash)
	seckeyStr := C.GoString(cSeckey)

	C.ReleaseStringUTFChars(env, hash, cHash)
	C.ReleaseStringUTFChars(env, seckey, cSeckey)

	hashBytes, _ := hex.DecodeString(hashStr)
	seckeyBytes, _ := hex.DecodeString(seckeyStr)

	var sk cipher.SecKey
	copy(sk[:], seckeyBytes[:32])

	var h cipher.SHA256
	copy(h[:], hashBytes[:32])

	sig := cipher.SignHash(h, sk)
	result := hex.EncodeToString(sig[:])

	return C.NewStringUTF(env, C.CString(result))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_addSHA256
func Java_com_aixwallet_crypto_skycoin_GoCrypto_addSHA256(env *C.JNIEnv, thiz C.jobject, a C.jstring, b C.jstring) C.jstring {
	cA := C.GetStringUTFChars(env, a)
	cB := C.GetStringUTFChars(env, b)

	aStr := C.GoString(cA)
	bStr := C.GoString(cB)

	C.ReleaseStringUTFChars(env, a, cA)
	C.ReleaseStringUTFChars(env, b, cB)

	aBytes, _ := hex.DecodeString(aStr)
	bBytes, _ := hex.DecodeString(bStr)

	var result [32]byte
	for i := 0; i < 32; i++ {
		result[i] = aBytes[i] + bBytes[i]
	}

	return C.NewStringUTF(env, C.CString(hex.EncodeToString(result[:])))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_sha256
func Java_com_aixwallet_crypto_skycoin_GoCrypto_sha256(env *C.JNIEnv, thiz C.jobject, data C.jstring) C.jstring {
	cData := C.GetStringUTFChars(env, data)
	dataStr := C.GoString(cData)
	C.ReleaseStringUTFChars(env, data, cData)

	dataBytes, _ := hex.DecodeString(dataStr)
	result := cipher.SumSHA256(dataBytes)

	return C.NewStringUTF(env, C.CString(hex.EncodeToString(result[:])))
}

func main() {}
