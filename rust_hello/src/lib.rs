use jni::JNIEnv;
use jni::objects::JClass;
use jni::sys::jstring;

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
