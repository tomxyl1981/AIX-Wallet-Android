#!/usr/bin/env python3
"""Extract and save Java test output"""

import subprocess
import os

# ANSI colors
GREEN = "\033[92m"
RED = "\033[91m"
RESET = "\033[0m"
YELLOW = "\033[93m"
BLUE = "\033[94m"

JAVA_SRC = "/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android"


def run_java_test():
    """Run Java test and capture output"""
    # Run the Gradle test
    result = subprocess.run(
        [
            "./gradlew",
            ":skycoin-wallet-core:testDebugUnitTest",
            "--tests",
            "com.aixwallet.crypto.skycoin.TestTxSerialization",
        ],
        capture_output=True,
        text=True,
        cwd="/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android",
    )

    # Read the test result XML
    xml_file = "/Users/xiaoyao/Desktop/AIXNew/AIX-Wallet-Android/skycoin-wallet-core/build/test-results/testDebugUnitTest/TEST-com.aixwallet.crypto.skycoin.TestTxSerialization.xml"

    if os.path.exists(xml_file):
        with open(xml_file, "r") as f:
            content = f.read()

        # Extract system-out section
        import re

        match = re.search(
            r"<system-out><!\[CDATA\[(.*?)\]\]></system-out>", content, re.DOTALL
        )
        if match:
            return match.group(1)

    return None


def main():
    print("=== Java Transaction Serialization Test ===\n")

    output = run_java_test()

    if output:
        print(output)

        # Save to file
        with open("java_output.txt", "w") as f:
            f.write(output)
        print("\nSaved to java_output.txt")
    else:
        print("No output found")


if __name__ == "__main__":
    main()
