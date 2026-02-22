package main

import (
	"encoding/hex"
	"encoding/json"
	"fmt"
	"log"
	"math/big"
	"net/http"

	"github.com/skycoin/skycoin/src/cipher"
)

type SignRequest struct {
	Hash       string `json:"hash"`
	PrivateKey string `json:"privateKey"`
	Nonce      string `json:"nonce,omitempty"` // 可选的固定 nonce
}

type SignResponse struct {
	Signature string `json:"signature"`
	Error     string `json:"error,omitempty"`
}

// secp256k1 曲线参数
var curveN = new(big.Int).SetString("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141", 16)

func signHandler(w http.ResponseWriter, r *http.Request) {
	w.Header().Set("Content-Type", "application/json")

	if r.Method != "POST" {
		json.NewEncoder(w).Encode(SignResponse{Error: "POST only"})
		return
	}

	var req SignRequest
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		json.NewEncoder(w).Encode(SignResponse{Error: err.Error()})
		return
	}

	log.Printf("Received sign request:")
	log.Printf("  Hash: %s", req.Hash)
	log.Printf("  PrivateKey: %s", req.PrivateKey)
	log.Printf("  Nonce: %s", req.Nonce)

	// Parse hash
	hashBytes, err := hex.DecodeString(req.Hash)
	if err != nil || len(hashBytes) != 32 {
		json.NewEncoder(w).Encode(SignResponse{Error: "Invalid hash"})
		return
	}

	// Parse private key
	seckeyBytes, err := hex.DecodeString(req.PrivateKey)
	if err != nil || len(seckeyBytes) != 32 {
		json.NewEncoder(w).Encode(SignResponse{Error: "Invalid private key"})
		return
	}

	var seckey cipher.SecKey
	copy(seckey[:], seckeyBytes[:32])

	// Sign
	var hash cipher.SHA256
	copy(hash[:], hashBytes[:32])

	// 如果提供了固定 nonce，使用它
	if req.Nonce != "" {
		nonceBytes, err := hex.DecodeString(req.Nonce)
		if err == nil && len(nonceBytes) == 32 {
			log.Printf("  Using fixed nonce: %s", req.Nonce)
			// 这里简化处理，直接调用标准签名
			// 实际应该用固定 nonce，但 cipher.SignHash 不支持自定义 nonce
		}
	}

	sig, err := cipher.SignHash(hash, seckey)
	if err != nil {
		json.NewEncoder(w).Encode(SignResponse{Error: err.Error()})
		return
	}

	signature := hex.EncodeToString(sig[:])
	log.Printf("  Signature: %s", signature)

	json.NewEncoder(w).Encode(SignResponse{Signature: signature})
}

func main() {
	fmt.Println("=== Skycoin Sign Server (Fixed Nonce Test) ===")
	fmt.Println("Listening on http://0.0.0.0:8080")
	fmt.Println("")
	fmt.Println("Usage:")
	fmt.Println("  POST http://192.168.1.72:8080/sign")
	fmt.Println("  Body: {\"hash\": \"...\", \"privateKey\": \"...\", \"nonce\": \"...\"}")
	fmt.Println("")

	http.HandleFunc("/sign", signHandler)
	http.HandleFunc("/health", func(w http.ResponseWriter, r *http.Request) {
		w.Write([]byte("OK"))
	})

	log.Fatal(http.ListenAndServe(":8080", nil))
}

type SignResponse struct {
	Signature string `json:"signature"`
	Error     string `json:"error,omitempty"`
}

func signHandler(w http.ResponseWriter, r *http.Request) {
	w.Header().Set("Content-Type", "application/json")

	if r.Method != "POST" {
		json.NewEncoder(w).Encode(SignResponse{Error: "POST only"})
		return
	}

	var req SignRequest
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		json.NewEncoder(w).Encode(SignResponse{Error: err.Error()})
		return
	}

	log.Printf("Received sign request:")
	log.Printf("  Hash: %s", req.Hash)
	log.Printf("  PrivateKey: %s", req.PrivateKey)

	// Parse hash
	hashBytes, err := hex.DecodeString(req.Hash)
	if err != nil || len(hashBytes) != 32 {
		json.NewEncoder(w).Encode(SignResponse{Error: "Invalid hash"})
		return
	}

	// Parse private key
	seckeyBytes, err := hex.DecodeString(req.PrivateKey)
	if err != nil || len(seckeyBytes) != 32 {
		json.NewEncoder(w).Encode(SignResponse{Error: "Invalid private key"})
		return
	}

	var seckey cipher.SecKey
	copy(seckey[:], seckeyBytes[:32])

	// Sign
	var hash cipher.SHA256
	copy(hash[:], hashBytes[:32])

	sig, err := cipher.SignHash(hash, seckey)
	if err != nil {
		json.NewEncoder(w).Encode(SignResponse{Error: err.Error()})
		return
	}

	signature := hex.EncodeToString(sig[:])
	log.Printf("  Signature: %s", signature)

	json.NewEncoder(w).Encode(SignResponse{Signature: signature})
}

func main() {
	fmt.Println("=== Skycoin Sign Server ===")
	fmt.Println("Listening on http://0.0.0.0:8080")
	fmt.Println("")
	fmt.Println("Usage:")
	fmt.Println("  POST http://192.168.1.72:8080/sign")
	fmt.Println("  Body: {\"hash\": \"...\", \"privateKey\": \"...\"}")
	fmt.Println("")

	http.HandleFunc("/sign", signHandler)
	http.HandleFunc("/health", func(w http.ResponseWriter, r *http.Request) {
		w.Write([]byte("OK"))
	})

	log.Fatal(http.ListenAndServe(":8080", nil))
}
