package main

import "C"
import (
	"encoding/hex"
	"strconv"
	"strings"

	"github.com/skycoin/skycoin/cipher"
	"github.com/skycoin/skycoin/cipher/encoder"
	"github.com/skycoin/skycoin/coin"
)

//export SerializeTransaction
func SerializeTransaction(
	innerHashHex *C.char,
	sigsData *C.char,
	inputsData *C.char,
	outputsData *C.char,
) *C.char {
	// Parse inner hash
	innerHashBytes, err := hex.DecodeString(C.GoString(innerHashHex))
	if err != nil {
		return C.CString("")
	}
	var innerHash cipher.SHA256
	copy(innerHash[:], innerHashBytes[:32])

	// Parse signatures (comma-separated hex strings)
	sigsHex := strings.Split(C.GoString(sigsData), ",")
	sigs := make([]cipher.Sig, len(sigsHex))
	for i, sigHex := range sigsHex {
		sigBytes, _ := hex.DecodeString(sigHex)
		copy(sigs[i][:], sigBytes[:65])
	}

	// Parse inputs (comma-separated hex strings)
	inputsHex := strings.Split(C.GoString(inputsData), ",")
	inputs := make([]cipher.SHA256, len(inputsHex))
	for i, inputHex := range inputsHex {
		inputBytes, _ := hex.DecodeString(inputHex)
		copy(inputs[i][:], inputBytes[:32])
	}

	// Parse outputs (format: addrHex,coins,hours;...)
	outputsRaw := strings.Split(C.GoString(outputsData), ";")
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

	// Create transaction
	txn := coin.Transaction{
		Length:    0,
		Type:      0,
		InnerHash: innerHash,
		Sigs:      sigs,
		In:        inputs,
		Out:       outputs,
	}

	// Serialize using Go's encoder
	serialized := encoder.Serialize(txn)
	return C.CString(hex.EncodeToString(serialized))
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
