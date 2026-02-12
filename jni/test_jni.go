package main

/*
#cgo LDFLAGS: -L. -lskycoin_jni
#include "libskycoin_jni.h"
*/
import "C"
import (
    "encoding/hex"
    "fmt"

    "github.com/skycoin/skycoin/cipher"
)

func main() {
    hashHex := "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20"
    seckeyHex := "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229"

    result := C.SignHash(C.CString(hashHex), C.CString(seckeyHex))
    resultStr := C.GoString(result)

    fmt.Println("========================================")
    fmt.Println("JNI SignHash Test")
    fmt.Println("========================================")
    fmt.Println("Hash:", hashHex)
    fmt.Println("Signature:", resultStr)

    // Verify with Go directly
    hashBytes, _ := hex.DecodeString(hashHex)
    seckeyBytes, _ := hex.DecodeString(seckeyHex)

    var hash cipher.SHA256
    var seckey cipher.SecKey
    copy(hash[:], hashBytes[:32])
    copy(seckey[:], seckeyBytes[:32])

    directSig := cipher.SignHash(hash, seckey)
    fmt.Println("\nDirect Go signature:", hex.EncodeToString(directSig[:]))
    fmt.Println("========================================")
}
