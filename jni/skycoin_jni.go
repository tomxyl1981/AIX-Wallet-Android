package main

/*
#include <stdlib.h>
#include <string.h>
*/
import "C"
import (
	"encoding/hex"
	"strconv"
	"strings"
	"unsafe"

	"github.com/skycoin/skycoin/cipher"
	"github.com/skycoin/skycoin/cipher/encoder"
	"github.com/skycoin/skycoin/coin"
)

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_serializeTransaction
func Java_com_aixwallet_crypto_skycoin_GoCrypto_serializeTransaction(env unsafe.Pointer, thiz unsafe.Pointer, innerHash unsafe.Pointer, sigs unsafe.Pointer, inputs unsafe.Pointer, outputs unsafe.Pointer) unsafe.Pointer {
	// Convert to Go strings
	innerHashStr := C.GoString((*C.char)(innerHash))
	sigsStr := C.GoString((*C.char)(sigs))
	inputsStr := C.GoString((*C.char)(inputs))
	outputsStr := C.GoString((*C.char)(outputs))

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

	serialized := encoder.Serialize(txn)
	return unsafe.Pointer(C.CString(hex.EncodeToString(serialized)))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_signHash
func Java_com_aixwallet_crypto_skycoin_GoCrypto_signHash(env unsafe.Pointer, thiz unsafe.Pointer, hash unsafe.Pointer, seckey unsafe.Pointer) unsafe.Pointer {
	hashStr := C.GoString((*C.char)(hash))
	seckeyStr := C.GoString((*C.char)(seckey))

	hashBytes, _ := hex.DecodeString(hashStr)
	seckeyBytes, _ := hex.DecodeString(seckeyStr)

	var sk cipher.SecKey
	copy(sk[:], seckeyBytes[:32])

	var h cipher.SHA256
	copy(h[:], hashBytes[:32])

	sig := cipher.SignHash(h, sk)
	return unsafe.Pointer(C.CString(hex.EncodeToString(sig[:])))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_addSHA256
func Java_com_aixwallet_crypto_skycoin_GoCrypto_addSHA256(env unsafe.Pointer, thiz unsafe.Pointer, a unsafe.Pointer, b unsafe.Pointer) unsafe.Pointer {
	aStr := C.GoString((*C.char)(a))
	bStr := C.GoString((*C.char)(b))

	aBytes, _ := hex.DecodeString(aStr)
	bBytes, _ := hex.DecodeString(bStr)

	var result [32]byte
	for i := 0; i < 32; i++ {
		result[i] = aBytes[i] + bBytes[i]
	}

	return unsafe.Pointer(C.CString(hex.EncodeToString(result[:])))
}

//export Java_com_aixwallet_crypto_skycoin_GoCrypto_sha256
func Java_com_aixwallet_crypto_skycoin_GoCrypto_sha256(env unsafe.Pointer, thiz unsafe.Pointer, data unsafe.Pointer) unsafe.Pointer {
	dataStr := C.GoString((*C.char)(data))

	dataBytes, _ := hex.DecodeString(dataStr)
	result := cipher.SumSHA256(dataBytes)
	return unsafe.Pointer(C.CString(hex.EncodeToString(result[:])))
}

func main() {}
