use jni::JNIEnv;
use jni::objects::JClass;
use jni::sys::{jlong, jstring};
use std::hint::black_box;
use std::time::Instant;

/// JNI function called from Kotlin via `RustBridge.helloFromRust()`.
///
/// The function name follows the JNI naming convention:
///   Java_{package}_{class}_{method}
///
/// where dots in the package path are replaced with underscores:
///   com.codeitsolo.rustiteropdemo.RustBridge.helloFromRust
///   → Java_com_codeitsolo_rustiteropdemo_RustBridge_helloFromRust
///
/// # Arguments
/// - `env`: The JNI environment handle — used to create Java objects (like strings)
/// - `_class`: Reference to the calling Java class (unused here, hence `_`)
///
/// # Returns
/// A `jstring` — a JNI string pointer that Kotlin receives as a `String`
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_codeitsolo_rustiteropdemo_RustBridge_helloFromRust(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    let greeting = "Hello from Rust!!! 🦀";

    // Convert the Rust &str into a Java/Kotlin String via JNI
    let output = env
        .new_string(greeting)
        .expect("Failed to create JNI string");

    // Return the raw jstring pointer
    output.into_raw()
}

/// Counts from 0 to 1 billion in a tight loop and returns elapsed time in milliseconds.
///
/// Uses `std::hint::black_box` on inputs and output to prevent the compiler from:
/// - folding the loop result at compile time (input barrier)
/// - eliminating the loop as dead code (output barrier)
/// without adding per-iteration overhead (unlike putting black_box inside the loop).
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_codeitsolo_rustiteropdemo_RustBridge_countToBillion(
    _env: JNIEnv,
    _class: JClass,
) -> jlong {
    let start = Instant::now();

    // black_box inside the loop prevents LLVM from proving counter == target
    // and eliminating the loop entirely. This is the standard Rust bench idiom.
    let mut counter: i64 = 0;
    let target: i64 = 1_000_000_000;

    while counter < target {
        counter = black_box(counter) + 1;
    }

    let elapsed = start.elapsed();
    elapsed.as_millis() as jlong
}
