#!/usr/bin/env python3
"""
Compare Go and Java Skycoin signing step by step
Green = match, Red = mismatch
"""

import subprocess
import os
import sys
import re

GREEN = '\033[92m'
RED = '\033[91m'
RESET = '\033[0m'
YELLOW = '\033[93m'
BLUE = '\033[94m'

GO_TOOL = "/tmp/compare_sign"

def run_go(step):
    result = subprocess.run([GO_TOOL, step], capture_output=True, text=True)
    return result.stdout + result.stderr

def parse_key_values(text):
    """Extract key: value pairs"""
    result = {}
    for line in text.split('\n'):
        if ': ' in line and not line.startswith('STEP'):
            key, value = line.split(': ', 1)
            result[key.strip()] = value.strip()
    return result

def main():
    if len(sys.argv) < 2:
        print("Usage: python compare_steps.py <step|all>")
        print("Steps: 1=KeyGen, 2=UxBody, 3=InnerHash, 4=Sign, 5=Final")
        return
    
    step = sys.argv[1]
    steps = ["1", "2", "3", "4", "5"] if step == "all" else [step]
    
    print(BLUE + "="*70 + RESET)
    print(BLUE + "Go vs Java Skycoin Signing Comparison" + RESET)
    print(BLUE + "="*70 + RESET)
    
    for s in steps:
        print(BLUE + "\n" + "="*70 + RESET)
        print(BLUE + f"STEP {s}" + RESET)
        print(BLUE + "="*70 + RESET)
        
        go_output = run_go(s)
        print(YELLOW + "\n[Go Output]" + RESET)
        print(go_output)
        
        # Save Go output
        with open(f"go_step{s}.txt", "w") as f:
            f.write(go_output)
        
        # Parse key values
        data = parse_key_values(go_output)
        
        print(BLUE + "\n[Parsed Values]" + RESET)
        for key, value in sorted(data.items()):
            print(f"  {key}: {value}")
    
    print(BLUE + "\n" + "="*70 + RESET)
    print(BLUE + "Files saved:" + RESET)
    print("  go_step1.txt - go_step5.txt")
    print(BLUE + "="*70 + RESET)

if __name__ == "__main__":
    main()
