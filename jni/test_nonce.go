package main

import (
	"encoding/hex"
	"fmt"
	"math/big"

	"github.com/skycoin/skycoin/src/cipher"
)

func main() {
	seckeyHex := "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229"
	hashHex := "d4049d5fb42922f79221cdb942614c092be0850a027208d11e29a831523028f2"

	// 标准 Go 签名 (随机 nonce)
	seckey := cipher.MustSecKeyFromHex(seckeyHex)
	hash, _ := cipher.SHA256FromHex(hashHex)

	sig1, _ := cipher.SignHash(hash, seckey)
	fmt.Printf("Go signature (random nonce): %s\n", hex.EncodeToString(sig1[:]))

	sig2, _ := cipher.SignHash(hash, seckey)
	fmt.Printf("Go signature 2 (random nonce): %s\n", hex.EncodeToString(sig2[:]))

	fmt.Printf("\n注意: 由于使用随机nonce,每次签名都不同\n")

	// 曲线参数
	curveN, _ := new(big.Int).SetString("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141", 16)
	halfN := new(big.Int).Div(curveN, big.NewInt(2))

	fmt.Printf("Curve N: %s\n", curveN.Text(16))
	fmt.Printf("Half N: %s\n", halfN.Text(16))
}
