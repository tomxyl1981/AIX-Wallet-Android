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
	"github.com/skycoin/skycoin/coin"
)

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_createTransactionNative
func Java_com_aixwallet_crypto_skycoin_GoCrypto_createTransactionNative(env *C.JNIEnv, thiz C.jobject,
	uxoutsData C.jstring, toAddress C.jstring, amount C.jstring, changeAddress C.jstring, changeHours C.jstring,
	privateKeyHex C.jstring) C.jstring {

	// Parse UXOuts data (format: uxid,address,coins,hours,srcTx;...)
	uxoutsStr := C.GoString(C.GetStringUTFChars(env, uxoutsData))
	C.ReleaseStringUTFChars(env, uxoutsData, C.GetStringUTFChars(env, uxoutsData))

	uxoutsRaw := strings.Split(uxoutsStr, ";")

	// Store API hashes (uxid) and UXOut data
	apiHashes := make([]cipher.SHA256, 0, len(uxoutsRaw))
	uxouts := make([]coin.UxOut, 0, len(uxoutsRaw))

	for _, uxRaw := range uxoutsRaw {
		parts := strings.Split(uxRaw, ",")
		if len(parts) != 5 {
			continue
		}

		// Part[0] is the uxid (UXOut hash)
		uxidHex := parts[0]
		uxidBytes, err := hex.DecodeString(uxidHex)
		if err != nil || len(uxidBytes) != 32 {
			continue
		}
		var uxid cipher.SHA256
		copy(uxid[:], uxidBytes[:32])
		apiHashes = append(apiHashes, uxid)

		// Parse other fields
		addr, _ := cipher.DecodeBase58Address(parts[1])
		coins, _ := strconv.ParseUint(parts[2], 10, 64)
		hours, _ := strconv.ParseUint(parts[3], 10, 64)
		srcTx, _ := hex.DecodeString(parts[4])

		var srcTxHash cipher.SHA256
		if len(srcTx) >= 32 {
			copy(srcTxHash[:], srcTx[:32])
		}

		uxouts = append(uxouts, coin.UxOut{
			Body: coin.UxBody{
				SrcTransaction: srcTxHash,
				Address:        addr,
				Coins:          coins,
				Hours:          hours,
			},
		})
	}

	// Parse other params
	toAddrStr := C.GoString(C.GetStringUTFChars(env, toAddress))
	C.ReleaseStringUTFChars(env, toAddress, C.GetStringUTFChars(env, toAddress))

	amountStr := C.GoString(C.GetStringUTFChars(env, amount))
	C.ReleaseStringUTFChars(env, amount, C.GetStringUTFChars(env, amount))

	changeAddrStr := C.GoString(C.GetStringUTFChars(env, changeAddress))
	C.ReleaseStringUTFChars(env, changeAddress, C.GetStringUTFChars(env, changeAddress))

	changeHoursStr := C.GoString(C.GetStringUTFChars(env, changeHours))
	C.ReleaseStringUTFChars(env, changeHours, C.GetStringUTFChars(env, changeHours))

	privKeyStr := C.GoString(C.GetStringUTFChars(env, privateKeyHex))
	C.ReleaseStringUTFChars(env, privateKeyHex, C.GetStringUTFChars(env, privateKeyHex))

	// Parse amounts
	amountVal, _ := strconv.ParseUint(amountStr, 10, 64)
	changeHoursVal, _ := strconv.ParseUint(changeHoursStr, 10, 64)

	toAddr, _ := cipher.DecodeBase58Address(toAddrStr)
	changeAddr, _ := cipher.DecodeBase58Address(changeAddrStr)

	// Parse private key and get address
	privKeyBytes, _ := hex.DecodeString(privKeyStr)
	var seckey cipher.SecKey
	copy(seckey[:], privKeyBytes[:32])
	pubkey := cipher.PubKeyFromSecKey(seckey)
	walletAddr := cipher.AddressFromPubKey(pubkey)

	// Calculate total coins and verify UXOut addresses match
	var totalCoins uint64
	validCount := 0
	for i, ux := range uxouts {
		if ux.Body.Address != walletAddr {
			continue
		}
		totalCoins += ux.Body.Coins
		validCount++
		// Move valid hash to correct position
		apiHashes[validCount-1] = apiHashes[i]
	}

	// Truncate apiHashes to valid count
	apiHashes = apiHashes[:validCount]

	changeCoins := totalCoins - amountVal

	// Create transaction
	txn := &coin.Transaction{}

	// Add inputs (use API provided uxid directly!)
	seckeys := make([]cipher.SecKey, len(apiHashes))
	for i, uxid := range apiHashes {
		txn.PushInput(uxid)
		seckeys[i] = seckey
	}

	// Add output to destination
	txn.PushOutput(toAddr, amountVal, 0)

	// Add change output if needed
	if changeCoins > 0 {
		txn.PushOutput(changeAddr, changeCoins, changeHoursVal)
	}

	// Sign inputs
	txn.SignInputs(seckeys)

	// Update header
	txn.UpdateHeader()

	// Serialize
	serialized := txn.Serialize()
	result := hex.EncodeToString(serialized)

	return C.NewStringUTF(env, C.CString(result))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_signHashNative
func Java_com_aixwallet_crypto_skycoin_GoCrypto_signHashNative(env *C.JNIEnv, thiz C.jobject,
	hashHex C.jstring, seckeyHex C.jstring) C.jstring {
	
	hashStr := C.GoString(C.GetStringUTFChars(env, hashHex))
	C.ReleaseStringUTFChars(env, hashHex, C.GetStringUTFChars(env, hashHex))
	
	seckeyStr := C.GoString(C.GetStringUTFChars(env, seckeyHex))
	C.ReleaseStringUTFChars(env, seckeyHex, C.GetStringUTFChars(env, seckeyHex))
	
	hashBytes, err := hex.DecodeString(hashStr)
	if err != nil || len(hashBytes) != 32 {
		return C.NewStringUTF(env, C.CString(""))
	}
	
	seckeyBytes, err := hex.DecodeString(seckeyStr)
	if err != nil || len(seckeyBytes) != 32 {
		return C.NewStringUTF(env, C.CString(""))
	}
	
	var seckey cipher.SecKey
	copy(seckey[:], seckeyBytes[:32])
	
	sig := cipher.SignHash(cipher.SumSHA256(hashBytes), seckey)
	result := hex.EncodeToString(sig[:])
	
	return C.NewStringUTF(env, C.CString(result))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_addSHA256
func Java_com_aixwallet_crypto_skycoin_GoCrypto_addSHA256(env *C.JNIEnv, thiz C.jobject,
	aHex C.jstring, bHex C.jstring) C.jstring {
	
	aStr := C.GoString(C.GetStringUTFChars(env, aHex))
	C.ReleaseStringUTFChars(env, aHex, C.GetStringUTFChars(env, aHex))
	
	bStr := C.GoString(C.GetStringUTFChars(env, bHex))
	C.ReleaseStringUTFChars(env, bHex, C.GetStringUTFChars(env, bHex))
	
	aBytes, err := hex.DecodeString(aStr)
	if err != nil {
		return C.NewStringUTF(env, C.CString(""))
	}
	
	bBytes, err := hex.DecodeString(bStr)
	if err != nil {
		return C.NewStringUTF(env, C.CString(""))
	}
	
	result := cipher.AddSHA256(cipher.SumSHA256(aBytes), cipher.SumSHA256(bBytes))
	return C.NewStringUTF(env, C.CString(hex.EncodeToString(result[:])))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_sha256
func Java_com_aixwallet_crypto_skycoin_GoCrypto_sha256(env *C.JNIEnv, thiz C.jobject,
	dataHex C.jstring) C.jstring {
	
	dataStr := C.GoString(C.GetStringUTFChars(env, dataHex))
	C.ReleaseStringUTFChars(env, dataHex, C.GetStringUTFChars(env, dataHex))
	
	dataBytes, err := hex.DecodeString(dataStr)
	if err != nil {
		return C.NewStringUTF(env, C.CString(""))
	}
	
	hash := cipher.SumSHA256(dataBytes)
	return C.NewStringUTF(env, C.CString(hex.EncodeToString(hash[:])))
}

func main() {}