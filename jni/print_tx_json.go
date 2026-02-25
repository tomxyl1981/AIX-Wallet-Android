package main

import (
	"encoding/hex"
	"encoding/json"
	"fmt"

	"github.com/skycoin/skycoin/src/cipher"
	"github.com/skycoin/skycoin/src/coin"
)

type TxJSON struct {
	Length    uint32       `json:"length"`
	Type      uint8        `json:"type"`
	InnerHash string       `json:"innerHash"`
	Sigs      []string     `json:"sigs"`
	Inputs    []string     `json:"inputs"`
	Outputs   []OutputJSON `json:"outputs"`
}

type OutputJSON struct {
	Address      string `json:"address"`
	AddressBytes string `json:"addressBytes"`
	Coins        uint64 `json:"coins"`
	Hours        uint64 `json:"hours"`
}

func main() {
	privKeyHex := "af56c673edb463eba0b64eaf273bf53cd17819caa106179eb62c702946a2c229"
	privKeyBytes, _ := hex.DecodeString(privKeyHex)
	var seckey cipher.SecKey
	copy(seckey[:], privKeyBytes)

	pubkey, _ := cipher.PubKeyFromSecKey(seckey)
	fromAddr := cipher.AddressFromPubKey(pubkey)

	fmt.Println("=== 发送方信息 ===")
	fmt.Printf("PublicKey: %x\n", pubkey[:])
	fmt.Printf("Address: %s\n", fromAddr.String())
	fmt.Printf("Address bytes: %x\n", fromAddr.Bytes())

	toAddr := fromAddr

	uxidHex := "0c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05"
	uxidBytes, _ := hex.DecodeString(uxidHex)
	var uxid cipher.SHA256
	copy(uxid[:], uxidBytes)

	txn := &coin.Transaction{}
	txn.PushInput(uxid)
	txn.PushOutput(toAddr, 100000000000, 0)
	txn.SignInputs([]cipher.SecKey{seckey})
	txn.UpdateHeader()

	fmt.Println("\n=== 交易结构 (序列化前) ===")
	txJSON := TxJSON{
		Length:    txn.Length,
		Type:      txn.Type,
		InnerHash: txn.InnerHash.Hex(),
		Sigs:      make([]string, len(txn.Sigs)),
		Inputs:    make([]string, len(txn.In)),
		Outputs:   make([]OutputJSON, len(txn.Out)),
	}

	for i, sig := range txn.Sigs {
		txJSON.Sigs[i] = sig.Hex()
	}
	for i, in := range txn.In {
		txJSON.Inputs[i] = in.Hex()
	}
	for i, out := range txn.Out {
		txJSON.Outputs[i] = OutputJSON{
			Address:      out.Address.String(),
			AddressBytes: hex.EncodeToString(out.Address.Bytes()),
			Coins:        out.Coins,
			Hours:        out.Hours,
		}
	}

	jsonBytes, _ := json.MarshalIndent(txJSON, "", "  ")
	fmt.Println(string(jsonBytes))

	serialized, _ := txn.Serialize()
	fmt.Printf("\n=== 序列化结果 ===\n")
	fmt.Printf("Hex: %x\n", serialized)
	fmt.Printf("Length: %d bytes\n", len(serialized))
}
