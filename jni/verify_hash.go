package main

import (
	"encoding/hex"
	"fmt"
	"github.com/skycoin/skycoin/src/cipher"
)

func main() {
	innerHashHex := "b98763b678965e9e0345fc8489812a009976a7ede2b674655aee7e37d976b02a"
	inputHashHex := "dceb6e7d24da37ea20b9133a37ce3c904ddcdd17744059159c2ca87ed088cc97"
	
	innerHash, _ := hex.DecodeString(innerHashHex)
	inputHash, _ := hex.DecodeString(inputHashHex)
	
	// Hash to sign = SHA256(innerHash || inputHash)
	combined := append(innerHash, inputHash...)
	hashToSign := cipher.SumSHA256(combined)
	
	fmt.Printf("InnerHash: %s\n", innerHashHex)
	fmt.Printf("InputHash: %s\n", inputHashHex)
	fmt.Printf("Combined: %x\n", combined)
	fmt.Printf("HashToSign: %s\n", hashToSign.Hex())
}
