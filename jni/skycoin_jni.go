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

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_createTransaction
func Java_com_aixwallet_crypto_skycoin_GoCrypto_createTransaction(env *C.JNIEnv, thiz C.jobject,
	uxoutsData C.jstring, toAddress C.jstring, amount C.jstring, changeAddress C.jstring, changeHours C.jstring,
	privateKeyHex C.jstring) C.jstring {

	// Parse UXOuts data (format: srcTx,address,coins,hours;...)
	uxoutsStr := C.GoString(C.GetStringUTFChars(env, uxoutsData))
	C.ReleaseStringUTFChars(env, uxoutsData, C.GetStringUTFChars(env, uxoutsData))

	uxoutsRaw := strings.Split(uxoutsStr, ";")
	uxouts := make([]coin.UxOut, 0, len(uxoutsRaw))
	for _, uxRaw := range uxoutsRaw {
		parts := strings.Split(uxRaw, ",")
		if len(parts) != 4 {
			continue
		}
		srcTx, _ := hex.DecodeString(parts[0])
		addr, _ := cipher.DecodeBase58Address(parts[1])
		coins, _ := strconv.ParseUint(parts[2], 10, 64)
		hours, _ := strconv.ParseUint(parts[3], 10, 64)

		var srcTxHash cipher.SHA256
		copy(srcTxHash[:], srcTx[:32])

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
	for i, ux := range uxouts {
		if ux.Body.Address != walletAddr {
			// Return error if UXOut address doesn't match
			return C.NewStringUTF(env, C.CString("ERROR: UXOut["+strconv.Itoa(i)+"] address "+ux.Body.Address.String()+" doesn't match wallet address "+walletAddr.String()))
		}
		totalCoins += ux.Body.Coins
	}
	changeCoins := totalCoins - amountVal

	// Create transaction
	txn := &coin.Transaction{}

	// Add inputs (UXOut hashes)
	seckeys := make([]cipher.SecKey, len(uxouts))
	for i, ux := range uxouts {
		uxHash := ux.Hash()
		txn.PushInput(uxHash)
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

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_hashUxOut
func Java_com_aixwallet_crypto_skycoin_GoCrypto_hashUxOut(env *C.JNIEnv, thiz C.jobject,
	srcTx C.jstring, address C.jstring, coins C.jstring, hours C.jstring) C.jstring {

	srcTxStr := C.GoString(C.GetStringUTFChars(env, srcTx))
	C.ReleaseStringUTFChars(env, srcTx, C.GetStringUTFChars(env, srcTx))

	addrStr := C.GoString(C.GetStringUTFChars(env, address))
	C.ReleaseStringUTFChars(env, address, C.GetStringUTFChars(env, address))

	coinsStr := C.GoString(C.GetStringUTFChars(env, coins))
	C.ReleaseStringUTFChars(env, coins, C.GetStringUTFChars(env, coins))

	hoursStr := C.GoString(C.GetStringUTFChars(env, hours))
	C.ReleaseStringUTFChars(env, hours, C.GetStringUTFChars(env, hours))

	srcTxBytes, _ := hex.DecodeString(srcTxStr)
	addr, _ := cipher.DecodeBase58Address(addrStr)
	coinsVal, _ := strconv.ParseUint(coinsStr, 10, 64)
	hoursVal, _ := strconv.ParseUint(hoursStr, 10, 64)

	var srcTxHash cipher.SHA256
	copy(srcTxHash[:], srcTxBytes[:32])

	ux := coin.UxOut{
		Body: coin.UxBody{
			SrcTransaction: srcTxHash,
			Address:        addr,
			Coins:          coinsVal,
			Hours:          hoursVal,
		},
	}

	hash := ux.Hash()
	result := hex.EncodeToString(hash[:])

	return C.NewStringUTF(env, C.CString(result))
}

func main() {}
