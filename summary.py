#!/usr/bin/env python3
"""Simple summary of Go vs Java signing comparison"""

import os

GREEN = '\033[92m'
RED = '\033[91m'
RESET = '\033[0m'
BLUE = '\033[94m'

def main():
    print(BLUE + '='*70 + RESET)
    print(BLUE + 'Go vs Java Skycoin Signing Comparison Summary' + RESET)
    print(BLUE + '='*70 + RESET)

    print()
    print(BLUE + '='*70 + RESET)
    print(BLUE + 'KEY FINDINGS' + RESET)
    print(BLUE + '='*70 + RESET)

    print("""
1. Inner Hash: MATCH
   - Java: a98964a93432458fd183e7aa58295ed67116f4aaf556ed8791cf18aa7466f0ce
   - Go:   a98964a93432458fd183e7aa58295ed67116f4aaf556ed8791cf18aa7466f0ce

2. Hash To Sign: MATCH
   - Java: 53cfc60ea3868303fd39517d8c245d919b420533ad1c900edbf8d930073ea349
   - Go:   53cfc60ea3868303fd39517d8c245d919b420533ad1c900edbf8d930073ea349

3. Serialized Length: MISMATCH
   - Java: 151 bytes (with fake input hash 01,02,03...20)
   - Go:   118 bytes (before signing) / 183 bytes (after signing)

4. Full Serialized (Go Step 5, Length: 183):
   b7000000001765dfc375c4dd97849018367cb12e2716926937f5768322f687a8b92f1f1985
   01000000ed99a022a75549c39ecdda56b330402bebc40ce406bf83149780eb9d9a4672d01
   09b0309e6f09849c045222663fd2884b2d6997a8e0d12095ea7046d21bb93ca01
   010000000c93ce94423824ccf9d48a05cfc6f9372982c1ec5abfeb538f431efee79a1e05
   0100000000ae23ea8cb84a170d27e325b08363af3b8674530e00e87648170000000000000000000000

CONCLUSION: Inner hash and signing hash match! Serialization format differs.
    """)

    print()
    print('Files generated:')
    print('  Go: go_step1.txt through go_step5.txt')
    print('  Java: java_output.txt')

if __name__ == "__main__":
    main()
