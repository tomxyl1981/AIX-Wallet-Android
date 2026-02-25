package main

import (
	"encoding/hex"
	"encoding/json"
	"fmt"

	"github.com/skycoin/skycoin/src/cipher"
	"github.com/skycoin/skycoin/src/cipher/encoder"
	"github.com/skycoin/skycoin/src/coin"
)

type TxJSON struct {
	Length    uint32       `json:"length"`
	Type      uint8        `json:"type"`
	InnerHash string       `json:"innerHash"`
	Inputs    []InputJSON  `json:"inputs"`
	Outputs   []OutputJSON `json:"outputs"`
}

type InputJSON struct {
	UxID         string `json:"uxid"`
	Address      string `json:"address"`
	AddressBytes string `json:"addressBytes"`
	Coins        uint64 `json:"coins"`
}

type OutputJSON struct {
	Address      string `json:"address"`
	AddressBytes string `json:"addressBytes"`
	Coins        uint64 `json:"coins"`
	Hours        uint64 `json:"hours"`
}

func main() {
	// 测试用例
	fromAddrStr := "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg"
	toAddrStr := "cdBPnQfzebgWQyzrgpNfxt9jPxum7QsfV2"
	changeAddrStr := "2D55rxQZa9H1s8BH7SFceti73gQqG3h3XMg"

	fromAddr, _ := cipher.DecodeBase58Address(fromAddrStr)
	toAddr, _ := cipher.DecodeBase58Address(toAddrStr)
	changeAddr, _ := cipher.DecodeBase58Address(changeAddrStr)

	fmt.Println("=== 地址信息 ===")
	fmt.Printf("发送方: %s\n", fromAddrStr)
	fmt.Printf("  Bytes (21): %x\n", fromAddr.Bytes())
	fmt.Printf("接收方: %s\n", toAddrStr)
	fmt.Printf("  Bytes (21): %x\n", toAddr.Bytes())
	fmt.Printf("找零方: %s\n", changeAddrStr)
	fmt.Printf("  Bytes (21): %x\n", changeAddr.Bytes())

	// 创建模拟的 UxID
	fakeUxID := cipher.SumSHA256([]byte("test uxid"))
	fmt.Printf("\nUxID: %s\n", fakeUxID.Hex())

	fmt.Println("\n=== 创建交易 ===")

	txn := &coin.Transaction{}
	txn.PushInput(fakeUxID)
	txn.PushOutput(toAddr, 10, 0)
	txn.PushOutput(changeAddr, 20, 0)
	txn.UpdateHeader()

	fmt.Printf("InnerHash: %s\n", txn.InnerHash.Hex())

	// 序列化 inputs
	type txInputs struct {
		In []cipher.SHA256
	}
	inputs := txInputs{In: txn.In}
	inputsBytes := encoder.Serialize(&inputs)
	inputsHex := hex.EncodeToString(inputsBytes)
	fmt.Printf("\nInputs hex: %s\n", inputsHex)

	// 序列化 outputs
	type txOutputs struct {
		Out []coin.TransactionOutput
	}
	outputs := txOutputs{Out: txn.Out}
	outputsBytes := encoder.Serialize(&outputs)
	outputsHex := hex.EncodeToString(outputsBytes)
	fmt.Printf("Outputs hex: %s\n", outputsHex)

	// Combined
	combined := append(inputsBytes, outputsBytes...)
	fmt.Printf("Combined hex: %s\n", hex.EncodeToString(combined))

	// Verify inner hash
	computedHash := cipher.SumSHA256(combined)
	fmt.Printf("Computed InnerHash: %s\n", computedHash.Hex())
	fmt.Printf("Match: %v\n", computedHash == txn.InnerHash)

	// 打印交易结构
	fmt.Println("\n=== 交易结构 JSON ===")
	txJSON := TxJSON{
		Length:    txn.Length,
		Type:      txn.Type,
		InnerHash: txn.InnerHash.Hex(),
		Inputs: []InputJSON{{
			UxID:         fakeUxID.Hex(),
			Address:      fromAddrStr,
			AddressBytes: hex.EncodeToString(fromAddr.Bytes()),
			Coins:        30,
		}},
		Outputs: []OutputJSON{
			{
				Address:      toAddrStr,
				AddressBytes: hex.EncodeToString(toAddr.Bytes()),
				Coins:        10,
				Hours:        0,
			},
			{
				Address:      changeAddrStr,
				AddressBytes: hex.EncodeToString(changeAddr.Bytes()),
				Coins:        20,
				Hours:        0,
			},
		},
	}

	jsonBytes, _ := json.MarshalIndent(txJSON, "", "  ")
	fmt.Println(string(jsonBytes))
}
