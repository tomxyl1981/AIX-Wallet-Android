package main

import (
	"encoding/hex"
	"encoding/json"
	"fmt"
	"log"
	"net/http"

	"github.com/skycoin/skycoin/src/cipher"
)

type SignRequest struct {
	Hash       string `json:"hash"`
	PrivateKey string `json:"privateKey"`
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
