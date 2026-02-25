package main

import (
	"encoding/hex"
	"fmt"
	"os/exec"
	"strings"
)

func main() {
	// 编译并运行 Java 测试
	cmd := exec.Command("java", "-cp", "/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/skycoin-wallet-core/build/classes/java/main",
		"com.aixwallet.crypto.skycoin.GoCompatibleSignature")
	output, _ := cmd.CombinedOutput()

	// 提取签名
	lines := strings.Split(string(output), "\n")
	var signature string
	for _, line := range lines {
		if strings.HasPrefix(line, "Signature: ") {
			signature = strings.TrimPrefix(line, "Signature: ")
			break
		}
	}

	fmt.Println("=== Go Signature (nonce=666...) ===")
	fmt.Println("5ab4689e400a4a160cf01cd44730845a54768df8547dcdf073d964f109f18c305a75bf804cde4bcce304713fae7c040691edc06f591b8ec7ce4415b53d62d51101")
	fmt.Println()
	fmt.Println("=== Java Signature ===")
	fmt.Println(signature)
}
