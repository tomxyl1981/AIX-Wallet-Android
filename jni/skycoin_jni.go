package main

/*
#include <stdlib.h>
#include <string.h>
#include <jni.h>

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

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_createAndSignTransaction
func Java_com_aixwallet_crypto_skycoin_GoCrypto_createAndSignTransaction(env *C.JNIEnv, thiz C.jobject,
	inputsData C.jstring, outputsData C.jstring, privateKeyHex C.jstring) C.jstring {

	// Parse inputs (comma-separated hex strings)
	inputsStr := C.GoString(C.GetStringUTFChars(env, inputsData))
	C.ReleaseStringUTFChars(env, inputsData, C.GetStringUTFChars(env, inputsData))

	inputsHex := strings.Split(inputsStr, ",")
	inputs := make([]cipher.SHA256, len(inputsHex))
	for i, inputHex := range inputsHex {
		inputBytes, _ := hex.DecodeString(inputHex)
		copy(inputs[i][:], inputBytes[:32])
	}

	// Parse outputs (format: addrHex,coins,hours;...)
	outputsStr := C.GoString(C.GetStringUTFChars(env, outputsData))
	C.ReleaseStringUTFChars(env, outputsData, C.GetStringUTFChars(env, outputsData))

	outputsRaw := strings.Split(outputsStr, ";")
	outputs := make([]coin.TransactionOutput, len(outputsRaw))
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

		outputs[i] = coin.TransactionOutput{
			Address: addr,
			Coins:   coins,
			Hours:   hours,
		}
	}

	// Parse private key
	privKeyStr := C.GoString(C.GetStringUTFChars(env, privateKeyHex))
	C.ReleaseStringUTFChars(env, privateKeyHex, C.GetStringUTFChars(env, privateKeyHex))

	privKeyBytes, _ := hex.DecodeString(privKeyStr)
	var seckey cipher.SecKey
	copy(seckey[:], privKeyBytes[:32])

	// Create transaction
	txn := &coin.Transaction{}

	// Add inputs
	for _, input := range inputs {
		txn.PushInput(input)
	}

	// Add outputs
	for _, output := range outputs {
		txn.PushOutput(output.Address, output.Coins, output.Hours)
	}

	// Sign inputs (Go automatically calculates InnerHash and signs)
	seckeys := make([]cipher.SecKey, len(inputs))
	for i := range seckeys {
		seckeys[i] = seckey
	}
	txn.SignInputs(seckeys)

	// Update header (sets Length, Type, InnerHash)
	txn.UpdateHeader()

	// Serialize
	serialized := txn.Serialize()
	result := hex.EncodeToString(serialized)

	return C.NewStringUTF(env, C.CString(result))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_serializeTransaction
func Java_com_aixwallet_crypto_skycoin_GoCrypto_serializeTransaction(env *C.JNIEnv, thiz C.jobject, innerHash C.jstring, sigs C.jstring, inputs C.jstring, outputs C.jstring) C.jstring {
	// For backward compatibility, but we should use createAndSignTransaction instead
	innerHashStr := C.GoString(C.GetStringUTFChars(env, innerHash))
	C.ReleaseStringUTFChars(env, innerHash, C.GetStringUTFChars(env, innerHash))

	sigsStr := C.GoString(C.GetStringUTFChars(env, sigs))
	C.ReleaseStringUTFChars(env, sigs, C.GetStringUTFChars(env, sigs))

	inputsStr := C.GoString(C.GetStringUTFChars(env, inputs))
	C.ReleaseStringUTFChars(env, inputs, C.GetStringUTFChars(env, inputs))

	outputsStr := C.GoString(C.GetStringUTFChars(env, outputs))
	C.ReleaseStringUTFChars(env, outputs, C.GetStringUTFChars(env, outputs))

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

	txn := coin.Transaction{
		Length:    0,
		Type:      0,
		InnerHash: innerHashArr,
		Sigs:      sigsArr,
		In:        inputsArr,
		Out:       outputsArr,
	}

	tempSerialized := encoder.Serialize(txn)
	actualSize := len(tempSerialized)
	txn.Length = uint32(actualSize)
	serialized := encoder.Serialize(txn)

	result := hex.EncodeToString(serialized)
	return C.NewStringUTF(env, C.CString(result))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_signHash
func Java_com_aixwallet_crypto_skycoin_GoCrypto_signHash(env *C.JNIEnv, thiz C.jobject, hash C.jstring, seckey C.jstring) C.jstring {
	hashStr := C.GoString(C.GetStringUTFChars(env, hash))
	C.ReleaseStringUTFChars(env, hash, C.GetStringUTFChars(env, hash))

	seckeyStr := C.GoString(C.GetStringUTFChars(env, seckey))
	C.ReleaseStringUTFChars(env, seckey, C.GetStringUTFChars(env, seckey))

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

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_hashInner
func Java_com_aixwallet_crypto_skycoin_GoCrypto_hashInner(env *C.JNIEnv, thiz C.jobject, inputs C.jstring, outputs C.jstring) C.jstring {
	inputsStr := C.GoString(C.GetStringUTFChars(env, inputs))
	C.ReleaseStringUTFChars(env, inputs, C.GetStringUTFChars(env, inputs))

	outputsStr := C.GoString(C.GetStringUTFChars(env, outputs))
	C.ReleaseStringUTFChars(env, outputs, C.GetStringUTFChars(env, outputs))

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

	txn := coin.Transaction{
		In:  inputsArr,
		Out: outputsArr,
	}

	innerHash := txn.HashInner()
	result := hex.EncodeToString(innerHash[:])

	return C.NewStringUTF(env, C.CString(result))
}

func main() {}
