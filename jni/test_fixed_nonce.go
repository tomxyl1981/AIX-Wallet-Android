package main

import (
	"crypto/sha256"
	"encoding/hex"
	"fmt"
	"math/big"

	"github.com/skycoin/skycoin/src/cipher"
	secp "github.com/skycoin/skycoin/src/cipher/secp256k1-go/secp256k1-go2"
)

var curveN = big.NewInt(0)
var halfN = big.NewInt(0)

func init() {
	curveN.SetString("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141", 16)
	halfN.Div(curveN, big.NewInt(2))
}

func signWithNonce(msg []byte, seckey []byte, nonce []byte) []byte {
	var s secp.Signature
	var recid int

	var seckeyNum secp.Number
	var msgNum secp.Number
	var nonceNum secp.Number

	seckeyNum.SetBytes(seckey)
	msgNum.SetBytes(msg)
	nonceNum.SetBytes(nonce)

	ret := s.Sign(&seckeyNum, &msgNum, &nonceNum, &recid)
	if ret != 1 {
		return nil
	}

	sigBytes := s.Bytes()
	result := make([]byte, 65)
	copy(result, sigBytes)
	result[64] = byte(recid)

	return result
}

func cipherSignHash(msg []byte, seckey []byte) ([]byte, error) {
	var sk cipher.SecKey
	copy(sk[:], seckey[:32])
	var h cipher.SHA256
	copy(h[:], msg[:32])
	sig, err := cipher.SignHash(h, sk)
	return sig[:], err
}

func main() {
	seckeyHex := "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229"
	hashHex := "d4049d5fb42922f79221cdb942614c092be0850a027208d11e29a831523028f2"
	nonceHex := "6666666666666666666666666666666666666666666666666666666666666666"

	seckey, _ := hex.DecodeString(seckeyHex)
	hash, _ := hex.DecodeString(hashHex)
	nonce, _ := hex.DecodeString(nonceHex)

	fmt.Println("=== Fixed nonce (6个6) ===")
	sig := signWithNonce(hash, seckey, nonce)
	if sig == nil {
		fmt.Println("签名失败!")
		return
	}
	fmt.Printf("Go signature: %s\n", hex.EncodeToString(sig))
	fmt.Printf("  R: %s\n", hex.EncodeToString(sig[:32]))
	fmt.Printf("  S: %s\n", hex.EncodeToString(sig[32:64]))
	fmt.Printf("  RecID: %d\n", sig[64])

	pubkey := secp.GeneratePublicKey(seckey)
	recoveredPubkey, _ := secp.RecoverPublicKey(hash, sig, int(sig[64]))
	if recoveredPubkey != nil {
		fmt.Printf("\nRecovered: %s\n", hex.EncodeToString(recoveredPubkey))
		fmt.Printf("Original:  %s\n", hex.EncodeToString(pubkey))
		if hex.EncodeToString(recoveredPubkey) == hex.EncodeToString(pubkey) {
			fmt.Println("✅ 公钥匹配!")
		} else {
			fmt.Println("❌ 公钥不匹配!")
		}
	}

	fmt.Println("\n=== Random nonce (标准 SignHash) ===")
	hash256 := sha256.Sum256(hash)
	sig2, _ := cipherSignHash(hash256[:], seckey)
	fmt.Printf("Signature: %s\n", hex.EncodeToString(sig2))
}
