#!/usr/bin/env python3
"""Simple Python to collect Go Skycoin signing steps"""

import subprocess

GO_TOOL = "/tmp/compare_sign"


def run_go(step):
    result = subprocess.run([GO_TOOL, step], capture_output=True, text=True)
    return result.stdout + result.stderr


def main():
    import sys

    if len(sys.argv) < 2:
        print("Usage: python collect_go.py <step|all>")
        print("Steps: 1=KeyGen, 2=Tx, 3=InnerHash, 4=Sign, 5=Final")
        return

    step = sys.argv[1]
    steps = ["1", "2", "3", "4", "5"] if step == "all" else [step]

    for s in steps:
        print(f"\n=== STEP {s} ===")
        output = run_go(s)
        print(output)

        filename = f"go_step{s}.txt"
        with open(filename, "w") as f:
            f.write(output)
        print(f"Saved to {filename}")


if __name__ == "__main__":
    main()
