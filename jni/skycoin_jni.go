package main

import "C"
import (
	"encoding/hex"

	"github.com/skycoin/skycoin/cipher"
)

//export SerializeTransaction
func SerializeTransaction(
	innerHashHex *C.char,
	sigsData *C.char,
	inputsData *C.char,
	outputsData *C.char,
) *C.char {
	return C.CString("TODO")
}

//export SignHash
func SignHash(hashHex *C.char, seckeyHex *C.char) *C.char {
	hashBytes, err := hex.DecodeString(C.GoString(hashHex))
	if err != nil {
		return C.CString("")
	}

	seckeyBytes, err := hex.DecodeString(C.GoString(seckeyHex))
	if err != nil {
		return C.CString("")
	}

	var sk cipher.SecKey
	copy(sk[:], seckeyBytes[:32])

	var hash cipher.SHA256
	copy(hash[:], hashBytes[:32])

	sig := cipher.SignHash(hash, sk)
	return C.CString(hex.EncodeToString(sig[:]))
}

//export AddSHA256
func AddSHA256(aHex *C.char, bHex *C.char) *C.char {
	aBytes, _ := hex.DecodeString(C.GoString(aHex))
	bBytes, _ := hex.DecodeString(C.GoString(bHex))

	var result [32]byte
	for i := 0; i < 32; i++ {
		result[i] = aBytes[i] + bBytes[i]
	}

	return C.CString(hex.EncodeToString(result[:]))
}

//export SHA256
func SHA256(dataHex *C.char) *C.char {
	dataBytes, _ := hex.DecodeString(C.GoString(dataHex))
	result := cipher.SumSHA256(dataBytes)
	return C.CString(hex.EncodeToString(result[:]))
}

func main() {}
