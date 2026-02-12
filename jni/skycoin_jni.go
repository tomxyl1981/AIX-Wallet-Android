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

	debugInfo := "=== Go JNI Transaction Creation ===\n"

	// Parse UXOuts data (format: srcTx,address,coins,hours;...)
	uxoutsStr := C.GoString(C.GetStringUTFChars(env, uxoutsData))
	C.ReleaseStringUTFChars(env, uxoutsData, C.GetStringUTFChars(env, uxoutsData))

	debugInfo += "Received uxoutsData length: " + strconv.Itoa(len(uxoutsStr)) + "\n"

	uxoutsRaw := strings.Split(uxoutsStr, ";")
	debugInfo += "Parsing " + strconv.Itoa(len(uxoutsRaw)) + " UXOuts\n"

	// Store API hashes and UXOut data separately
	apiHashes := make([]cipher.SHA256, 0, len(uxoutsRaw))
	uxouts := make([]coin.UxOut, 0, len(uxoutsRaw))

	for i, uxRaw := range uxoutsRaw {
		parts := strings.Split(uxRaw, ",")
		if len(parts) != 5 {
			debugInfo += "UXOut[" + strconv.Itoa(i) + "]: SKIP (invalid format, got " + strconv.Itoa(len(parts)) + " parts, expected 5)\n"
			continue
		}

		// Part[0] is the uxid (UXOut hash) - use this as input hash!
		uxidHex := parts[0]
		uxidBytes, _ := hex.DecodeString(uxidHex)
		if len(uxidBytes) != 32 {
			debugInfo += "UXOut[" + strconv.Itoa(i) + "]: SKIP (invalid uxid length: " + strconv.Itoa(len(uxidBytes)) + ")\n"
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
		if len(srcTx) != 32 {
			debugInfo += "UXOut[" + strconv.Itoa(i) + "]: SKIP (invalid srcTx length: " + strconv.Itoa(len(srcTx)) + ")\n"
			continue
		}
		srcTxShort := parts[4]
		if len(srcTxShort) > 16 {
			srcTxShort = srcTxShort[:16]
		}
		debugInfo += "UXOut[" + strconv.Itoa(i) + "]: uxid=" + uxidHex + ", addr=" + parts[1] + ", coins=" + parts[2] + ", hours=" + parts[3] + ", srcTx=" + srcTxShort + "...\n"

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
	debugInfo += "Wallet address from private key: " + walletAddr.String() + "\n"

	// Calculate total coins and verify UXOut addresses match
	var totalCoins uint64
	for i, ux := range uxouts {
		uxAddr := ux.Body.Address.String()
		walletAddrStr := walletAddr.String()
		debugInfo += "Checking UXOut[" + strconv.Itoa(i) + "]: uxAddr=" + uxAddr + ", walletAddr=" + walletAddrStr + "\n"
		if ux.Body.Address != walletAddr {
			// Return error if UXOut address doesn't match
			errorMsg := "ERROR: UXOut[" + strconv.Itoa(i) + "] address " + uxAddr + " doesn't match wallet address " + walletAddrStr + "\n\nDebug Info:\n" + debugInfo
			return C.NewStringUTF(env, C.CString(errorMsg))
		}
		totalCoins += ux.Body.Coins
	}
	debugInfo += "Total coins: " + strconv.FormatUint(totalCoins, 10) + "\n"
	changeCoins := totalCoins - amountVal
	debugInfo += "Change coins: " + strconv.FormatUint(changeCoins, 10) + "\n"

	// Create transaction
	debugInfo += "Creating transaction...\n"
	txn := &coin.Transaction{}

	// Add inputs (use API provided hashes directly! Don't recalculate)
	seckeys := make([]cipher.SecKey, len(apiHashes))
	for i, apiHash := range apiHashes {
		apiHashHex := hex.EncodeToString(apiHash[:])
		debugInfo += "Adding input[" + strconv.Itoa(i) + "]: Using API hash=" + apiHashHex + "\n"
		txn.PushInput(apiHash)
		seckeys[i] = seckey
	}
	debugInfo += "Total inputs: " + strconv.Itoa(len(txn.In)) + "\n"

	// Add output to destination
	debugInfo += "Adding output to: " + toAddrStr + " amount=" + amountStr + " hours=0\n"
	txn.PushOutput(toAddr, amountVal, 0)

	// Add change output if needed
	if changeCoins > 0 {
		debugInfo += "Adding change output to: " + changeAddrStr + " amount=" + strconv.FormatUint(changeCoins, 10) + " hours=" + changeHoursStr + "\n"
		txn.PushOutput(changeAddr, changeCoins, changeHoursVal)
	}
	debugInfo += "Total outputs: " + strconv.Itoa(len(txn.Out)) + "\n"

	// Calculate inner hash before signing
	innerHash := txn.HashInner()
	debugInfo += "Inner hash: " + hex.EncodeToString(innerHash[:]) + "\n"

	// Sign inputs
	debugInfo += "Signing inputs...\n"
	txn.SignInputs(seckeys)
	debugInfo += "Signatures created: " + strconv.Itoa(len(txn.Sigs)) + "\n"
	for i, sig := range txn.Sigs {
		sigHex := hex.EncodeToString(sig[:])
		debugInfo += "Sig[" + strconv.Itoa(i) + "]: " + sigHex[:16] + "... (len=" + strconv.Itoa(len(sig)) + ")\n"
	}

	// Update header
	debugInfo += "Updating header...\n"
	txn.UpdateHeader()
	debugInfo += "Transaction Length: " + strconv.FormatUint(uint64(txn.Length), 10) + "\n"
	debugInfo += "Transaction Type: " + strconv.Itoa(int(txn.Type)) + "\n"

	// Serialize
	debugInfo += "Serializing transaction...\n"
	serialized := txn.Serialize()
	debugInfo += "Serialized length: " + strconv.Itoa(len(serialized)) + "\n"
	result := hex.EncodeToString(serialized)
	debugInfo += "Serialized hex (first 100): " + result[:min(100, len(result))] + "...\n"
	debugInfo += "=== Transaction Creation Complete ===\n"

	// Return both result and debug info (separated by marker)
	fullResult := result + "\n__DEBUG_INFO__\n" + debugInfo
	return C.NewStringUTF(env, C.CString(fullResult))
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

func min(a, b int) int {
	if a < b {
		return a
	}
	return b
}

func main() {}
