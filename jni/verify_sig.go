package main

import (
	"encoding/hex"
	"fmt"

	"github.com/skycoin/skycoin/src/cipher"
)

func main() {
	// 使用相同的私钥和哈希
	seckeyHex := "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229"
	seckey := cipher.MustSecKeyFromHex(seckeyHex)

	hashHex := "d4049d5fb42922f79221cdb942614c092be0850a027208d11e29a831523028f2"
	hash, _ := cipher.SHA256FromHex(hashHex)

	// 用 Go 生成签名
	goSig, _ := cipher.SignHash(hash, seckey)
	fmt.Printf("Go signature: %s\n", hex.EncodeToString(goSig[:]))

	// 验证 Go 签名
	pubkey, _ := cipher.PubKeyFromSecKey(seckey)
	addr := cipher.AddressFromPubKey(pubkey)
	err := cipher.VerifyAddressSignedHash(addr, goSig, hash)
	if err != nil {
		fmt.Printf("Go verify ERROR: %v\n", err)
	} else {
		fmt.Printf("Go verify: OK\n")
	}

	// 现在测试 Java 签名
	// 注意：由于使用随机 nonce，我们需要验证签名本身是否有效（能恢复正确的地址）
	fmt.Printf("\n--- Testing if Java can produce valid signature ---\n")
	fmt.Printf("This requires the Java implementation to use the same curve parameters and algorithm.\n")
}
