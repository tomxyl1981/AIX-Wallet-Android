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

//export serializeTransaction
func serializeTransaction(innerHashHex, sigsData, inputsData, outputsData *C.char) *C.char {
	innerHash := C.GoString(innerHashHex)
	sigs := C.GoString(sigsData)
	inputs := C.GoString(inputsData)
	outputs := C.GoString(outputsData)

	innerHashBytes, _ := hex.DecodeString(innerHash)
	var innerHashArr cipher.SHA256
	copy(innerHashArr[:], innerHashBytes[:32])

	sigsHex := strings.Split(sigs, ",")
	sigsArr := make([]cipher.Sig, len(sigsHex))
	for i, sigHex := range sigsHex {
		sigBytes, _ := hex.DecodeString(sigHex)
		copy(sigsArr[i][:], sigBytes[:65])
	}

	inputsHex := strings.Split(inputs, ",")
	inputsArr := make([]cipher.SHA256, len(inputsHex))
	for i, inputHex := range inputsHex {
		inputBytes, _ := hex.DecodeString(inputHex)
		copy(inputsArr[i][:], inputBytes[:32])
	}

	outputsRaw := strings.Split(outputs, ";")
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
	return C.CString(hex.EncodeToString(serialized))
}

//export signHash
func signHash(hashHex, seckeyHex *C.char) *C.char {
	hash := C.GoString(hashHex)
	seckey := C.GoString(seckeyHex)

	hashBytes, _ := hex.DecodeString(hash)
	seckeyBytes, _ := hex.DecodeString(seckey)

	var sk cipher.SecKey
	copy(sk[:], seckeyBytes[:32])

	var h cipher.SHA256
	copy(h[:], hashBytes[:32])

	sig := cipher.SignHash(h, sk)
	return C.CString(hex.EncodeToString(sig[:]))
}

//export addSHA256
func addSHA256(aHex, bHex *C.char) *C.char {
	a := C.GoString(aHex)
	b := C.GoString(bHex)

	aBytes, _ := hex.DecodeString(a)
	bBytes, _ := hex.DecodeString(b)

	var result [32]byte
	for i := 0; i < 32; i++ {
		result[i] = aBytes[i] + bBytes[i]
	}

	return C.CString(hex.EncodeToString(result[:]))
}

//export sha256
func sha256(dataHex *C.char) *C.char {
	data := C.GoString(dataHex)
	dataBytes, _ := hex.DecodeString(data)

	result := cipher.SumSHA256(dataBytes)
	return C.CString(hex.EncodeToString(result[:]))
}

func main() {
	_ = unsafe.Pointer(nil)
}
