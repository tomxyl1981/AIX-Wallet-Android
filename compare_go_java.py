#!/usr/bin/env python3
"""Compare Go and Java Skycoin signing outputs"""

import os
import re

# ANSI colors
GREEN = "\033[92m"
RED = "\033[91m"
RESET = "\033[0m"
YELLOW = "\033[93m"
BLUE = "\033[94m"


def parse_section(output, section_name):
    """Parse a section from output"""
    pattern = f"=== {section_name} ===(.*?)(?:===|$)"
    match = re.search(pattern, output, re.DOTALL)
    if match:
        return match.group(1).strip()
    return None


def parse_simple_section(output, start_marker, end_marker=None):
    """Parse a simple section between markers"""
    start_idx = output.find(start_marker)
    if start_idx == -1:
        return None
    start_idx += len(start_marker)
    if end_marker:
        end_idx = output.find(end_marker, start_idx)
        if end_idx == -1:
            return None
        return output[start_idx:end_idx].strip()
    return output[start_idx:].strip()


def parse_key_values(section):
    """Parse key: value pairs from section"""
    result = {}
    if section:
        for line in section.split("\n"):
            line = line.strip()
            if ": " in line:
                key, value = line.split(": ", 1)
                result[key.strip()] = value.strip()
    return result


def compare_values(go_data, java_data, title):
    """Compare key values"""
    print(f"\n{BLUE}{'=' * 60}{RESET}")
    print(f"{BLUE}{title}{RESET}")
    print(f"{BLUE}{'=' * 60}\n")

    all_match = True
    all_keys = set(go_data.keys()) | set(java_data.keys())

    for key in sorted(all_keys):
        go_val = go_data.get(key, "")
        java_val = java_data.get(key, "")

        if go_val and java_val:
            if go_val == java_val:
                print(f"  {key}: {GREEN}{go_val} ✓{RESET}")
            else:
                print(f"  {key}:")
                print(f"    Go:   {RED}{go_val}{RESET}")
                print(f"    Java: {RED}{java_val}{RESET}")
                all_match = False
        elif go_val:
            print(f"  {key}:")
            print(f"    Go:   {GREEN}{go_val}{RESET}")
            print(f"    Java: {RED}MISSING{RESET}")
            all_match = False
        elif java_val:
            print(f"  {key}:")
            print(f"    Go:   {RED}MISSING{RESET}")
            print(f"    Java: {GREEN}{java_val}{RESET}")

    return all_match


def main():
    print(f"{BLUE}{'=' * 70}{RESET}")
    print(f"{BLUE}Go and Java Skycoin Signing Comparison{RESET}")
    print(f"{BLUE}{'=' * 70}{RESET}")

    # Read Go outputs
    go_files = {
        "Step 1": "go_step1.txt",
        "Step 2": "go_step2.txt",
        "Step 3": "go_step3.txt",
        "Step 4": "go_step4.txt",
        "Step 5": "go_step5.txt",
    }

    # Read Java output
    java_file = "java_output.txt"

    go_outputs = {}
    for step, filename in go_files.items():
        if os.path.exists(filename):
            with open(filename, "r") as f:
                go_outputs[step] = f.read()
        else:
            print(f"{RED}Warning: {filename} not found{RESET}")
            go_outputs[step] = ""

    if os.path.exists(java_file):
        with open(java_file, "r") as f:
            java_output = f.read()
    else:
        print(f"{RED}Warning: {java_file} not found{RESET}")
        java_output = ""

    # Compare Key Generation from Step 1
    print(f"\n{BLUE}{'#' * 70}{RESET}")
    print(f"{BLUE}# STEP 1: KEY GENERATION{RESET}")
    print(f"{BLUE}{'#' * 70}{RESET}")

    go_section = parse_section(go_outputs.get("Step 1", ""), "KEY GENERATION")
    if go_section:
        go_data = parse_key_values(go_section)
        compare_values(go_data, {}, "KEY GENERATION (Go only)")
    else:
        print(f"{RED}Could not parse Go Step 1{RESET}")

    # Compare Transaction Serialization
    print(f"\n{BLUE}{'#' * 70}{RESET}")
    print(f"{BLUE}# TRANSACTION SERIALIZATION (Java vs Go Expected){RESET}")
    print(f"{BLUE}{'#' * 70}{RESET}")

    # Parse Java output
    java_data = {}
    java_section = parse_simple_section(java_output, "Inner hash:")
    if java_section:
        for line in java_section.split("\n")[:3]:  # First 3 lines
            if ": " in line:
                key, value = line.split(": ", 1)
                java_data[key.strip()] = value.strip()

    # Parse Go expected from Java output
    go_expected = {}
    go_section = parse_simple_section(java_output, "Go Expected:")
    if go_section:
        for line in go_section.split("\n"):
            if ": " in line:
                key, value = line.split(": ", 1)
                go_expected[key.strip()] = value.strip()

    compare_values(go_expected, java_data, "Java Test Output vs Go Expected")

    # Compare detailed steps from Go
    print(f"\n{BLUE}{'#' * 70}{RESET}")
    print(f"{BLUE}# STEP 3: INNER HASH DETAILS (Go only){RESET}")
    print(f"{BLUE}{'#' * 70}{RESET}")

    go_section = parse_section(go_outputs.get("Step 3", ""), "INNER HASH")
    if go_section:
        go_data = parse_key_values(go_section)
        compare_values(go_data, {}, "INNER HASH (Go only)")

    print(f"\n{BLUE}{'#' * 70}{RESET}")
    print(f"{BLUE}# STEP 4: SIGNATURE DETAILS (Go only){RESET}")
    print(f"{BLUE}{'#' * 70}{RESET}")

    go_section = parse_section(go_outputs.get("Step 4", ""), "SIGNED TRANSACTION")
    if go_section:
        go_data = parse_key_values(go_section)
        compare_values(go_data, {}, "SIGNED TRANSACTION (Go only)")

    print(f"\n{BLUE}{'=' * 70}{RESET}")
    print(f"{BLUE}FILES GENERATED:{RESET}")
    print(f"  Go outputs: {', '.join(go_files.values())}")
    print(f"  Java output: {java_file}")
    print(f"{BLUE}{'=' * 70}{RESET}")


if __name__ == "__main__":
    main()
