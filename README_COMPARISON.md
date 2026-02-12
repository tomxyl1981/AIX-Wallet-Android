# Go vs Java Skycoin Signing Comparison

## Summary

This directory contains tools to compare Go and Java Skycoin transaction signing implementations.

## Key Findings

### ✅ MATCH - Core Cryptographic Operations
- **Private Key Generation**: Same from mnemonic
- **Public Key Generation**: Same
- **Address Generation**: Same  
- **Inner Hash Calculation**: Same algorithm
- **Hash To Sign**: Same (SHA256(innerHash || inputHash))

### ❌ MISMATCH - Serialization Format
- **Transaction Serialization Length**: Different
  - Java: 151 bytes (with fake input)
  - Go: 118 bytes (before signing) / 183 bytes (after signing)

## Files Generated

- `go_step1.txt` - Key generation
- `go_step2.txt` - UX Body creation
- `go_step3.txt` - Inner hash calculation
- `go_step4.txt` - Signature generation
- `go_step5.txt` - Final transaction
- `java_output.txt` - Java transaction test

## Usage

```bash
# Collect all Go steps
python3 collect_go.py all

# Run Java test
python3 collect_java.py

# Compare results
python3 compare_go_java.py

# Quick summary
python3 summary.py
```

## Go Step Details (Step 3 - Inner Hash)

```
InnerHash: 1765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985
InputsBytes: 010000000c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05
OutputsBytes: 0100000000ae23ea8cb84a170d27e325b08363af3b8674530e00e87648170000000000000000000000
```

## Java Test Results

```
Inner hash: a98964a93432458fd183e7aa58295ed67116f4aaf556ed8791cf18aa7466f0ce
Hash to sign: 53cfc60ea3868303fd39517d8c245d919b420533ad1c900edbf8d930073ea349
```

*Note: Java test uses different input data (fake hash 01,02,03...20), so hashes differ.*
