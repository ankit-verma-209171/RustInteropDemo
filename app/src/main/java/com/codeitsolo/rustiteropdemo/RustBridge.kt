package com.codeitsolo.rustiteropdemo

/**
 * Bridge object that loads the Rust shared library and exposes its functions.
 *
 * How it works:
 * 1. [System.loadLibrary] loads `librust_hello.so` from `jniLibs/{abi}/`
 * 2. The `external` keyword tells the JVM this function is implemented in native code
 * 3. At runtime, JNI matches functions to the Rust implementations by name
 */
object RustBridge {

    init {
        // Loads librust_hello.so — note: omit the "lib" prefix and ".so" suffix
        System.loadLibrary("rust_hello")
    }

    /**
     * Calls into the Rust library and returns a greeting string.
     *
     * The actual implementation is in `rust_hello/src/lib.rs`.
     */
    external fun helloFromRust(): String

    /**
     * Counts from 0 to 1 billion in Rust and returns elapsed time in milliseconds.
     *
     * The actual implementation is in `rust_hello/src/lib.rs`.
     */
    external fun countToBillion(): Long
}
