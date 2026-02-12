#!/bin/bash
# Build script for Go JNI library

set -e

cd "$(dirname "$0")"

# Set up Go environment for cross-compilation to Android
export ANDROID_NDK_HOME=${ANDROID_NDK_HOME:-/opt/android-ndk}
export CGO_ENABLED=1
export GOOS=android
export GOARCH=arm64

# Build for Android ARM64
echo "Building for Android ARM64..."
export GOFLAGS=-tags=mobile

# Try to build
if [ -d "$ANDROID_NDK_HOME" ]; then
    # Set NDK toolchain
    export CC=$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/darwin-x86_64/bin/aarch64-linux-android21-clang
    export CXX=$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/darwin-x86_64/bin/aarch64-linux-android21-clang++

    go build -buildmode=c-shared -o libskycoin_jni.so skycoin_jni.go
    echo "Built libskycoin_jni.so"
else
    echo "Android NDK not found at $ANDROID_NDK_HOME"
    echo "Building for desktop first for testing..."

    # Build for desktop
    go build -buildmode=c-shared -o libskycoin_jni.dylib skycoin_jni.go
    echo "Built libskycoin_jni.dylib"
fi

echo "Build complete!"
