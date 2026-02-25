package main

import (
	"fmt"

	"github.com/skycoin/skycoin/src/cipher"
	"github.com/skycoin/skycoin/src/cipher/encoder"
	"github.com/skycoin/skycoin/src/coin"
)

func main() {
	fromAddrStr := "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg"
	toAddrStr := "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2"

	fromAddr, _ := cipher.DecodeBase58Address(fromAddrStr)
	toAddr, _ := cipher.DecodeBase58Address(toAddrStr)

	fmt.Println("========================================")
	fmt.Println("STEP 1: 解析地址内部结构")
	fmt.Println("========================================")
	
	fmt.Printf("\n发送方地址: %s\n", fromAddrStr)
	fmt.Printf("  Version: %02x\n", fromAddr.Version)
	fmt.Printf("  Key (20 bytes): %x\n", fromAddr.Key[:])
	fmt.Printf("  Bytes() (25 bytes): %x\n", fromAddr.Bytes())
	
	tmp := make([]byte, 21)
	copy(tmp[0:20], fromAddr.Key[:])
	tmp[20] = fromAddr.Version
	fmt.Printf("  Version+Key (21 bytes): %x\n", tmp)
	
	fmt.Printf("\n接收方地址: %s\n", toAddrStr)
	fmt.Printf("  Version: %02x\n", toAddr.Version)
	fmt.Printf("  Key (20 bytes): %x\n", toAddr.Key[:])
	fmt.Printf("  Bytes() (25 bytes): %x\n", toAddr.Bytes())
	
	tmp2 := make([]byte, 21)
	copy(tmp2[0:20], toAddr.Key[:])
	tmp2[20] = toAddr.Version
	fmt.Printf("  Version+Key (21 bytes): %x\n", tmp2)

	fmt.Println("\n========================================")
	fmt.Println("STEP 2: 单个 TransactionOutput 编码")
	fmt.Println("========================================")
	
	output := coin.TransactionOutput{
		Address: toAddr,
		Coins:   10,
		Hours:   0,
	}
	
	outputBytes := encoder.Serialize(&output)
	fmt.Printf("\nOutput 结构:\n")
	fmt.Printf("  Address: %s\n", toAddrStr)
	fmt.Printf("  Coins: %d\n", output.Coins)
	fmt.Printf("  Hours: %d\n", output.Hours)
	fmt.Printf("\n编码后字节 (%d bytes):\n", len(outputBytes))
	fmt.Printf("  Hex: %x\n", outputBytes)
	
	fmt.Printf("\n逐字节分析:\n")
	fmt.Printf("  [0:21]  Address: %x\n", outputBytes[0:21])
	fmt.Printf("  [21:29] Coins:   %x (值=%d)\n", outputBytes[21:29], output.Coins)
	fmt.Printf("  [29:37] Hours:   %x (值=%d)\n", outputBytes[29:37], output.Hours)

	fmt.Println("\n========================================")
	fmt.Println("STEP 3: 多个 Outputs 数组编码")
	fmt.Println("========================================")
	
	outputs := []coin.TransactionOutput{
		{Address: toAddr, Coins: 10, Hours: 0},
		{Address: fromAddr, Coins: 20, Hours: 0},
	}
	
	type txOutputs struct {
		Out []coin.TransactionOutput
	}
	txOut := txOutputs{Out: outputs}
	outputsBytes := encoder.Serialize(&txOut)
	
	fmt.Printf("\nOutputs 数组 (2个元素):\n")
	for i, o := range outputs {
		fmt.Printf("  [%d] Address=%s, Coins=%d, Hours=%d\n", i, 
			o.Address.String(), o.Coins, o.Hours)
	}
	fmt.Printf("\n编码后字节 (%d bytes):\n", len(outputsBytes))
	fmt.Printf("  Hex: %x\n", outputsBytes)
	
	fmt.Printf("\n逐部分分析:\n")
	fmt.Printf("  [0:4]   Count:     %x (值=%d)\n", outputsBytes[0:4], len(outputs))
	pos := 4
	for i := range outputs {
		fmt.Printf("  [%d:%d] Output[%d]:\n", pos, pos+37, i)
		fmt.Printf("          Address: %x\n", outputsBytes[pos:pos+21])
		fmt.Printf("          Coins:   %x\n", outputsBytes[pos+21:pos+29])
		fmt.Printf("          Hours:   %x\n", outputsBytes[pos+29:pos+37])
		pos += 37
	}

	fmt.Println("\n========================================")
	fmt.Println("STEP 4: Inputs 数组编码")
	fmt.Println("========================================")
	
	fakeUxID := cipher.SumSHA256([]byte("test uxid"))
	inputs := []cipher.SHA256{fakeUxID}
	
	type txInputs struct {
		In []cipher.SHA256
	}
	txIn := txInputs{In: inputs}
	inputsBytes := encoder.Serialize(&txIn)
	
	fmt.Printf("\nInputs 数组 (1个元素):\n")
	fmt.Printf("  [0] UxID: %x\n", fakeUxID[:])
	fmt.Printf("\n编码后字节 (%d bytes):\n", len(inputsBytes))
	fmt.Printf("  Hex: %x\n", inputsBytes)
	fmt.Printf("\n逐部分分析:\n")
	fmt.Printf("  [0:4]   Count:  %x\n", inputsBytes[0:4])
	fmt.Printf("  [4:36]  UxID:   %x\n", inputsBytes[4:36])

	fmt.Println("\n========================================")
	fmt.Println("STEP 5: 完整 InnerHash 计算")
	fmt.Println("========================================")
	
	combined := append(inputsBytes, outputsBytes...)
	fmt.Printf("\nCombined (%d bytes):\n", len(combined))
	fmt.Printf("  Hex: %x\n", combined)
	
	innerHash := cipher.SumSHA256(combined)
	fmt.Printf("\nInnerHash: %x\n", innerHash[:])
}
