# ⚡ Rust Interop Demo — JVM vs Rust Benchmark

An Android app that demonstrates Rust ↔ Kotlin interop via JNI, featuring a live **"Count to 1 Billion"** race between Kotlin/JVM and native Rust code.

## 📸 Demo

| Idle | Racing | Result |
|------|--------|--------|
| Two cards showing Kotlin (JVM) and Rust (Native) | Spinners animate as both count concurrently | Winner displayed with speedup multiplier |

## 🏗️ Architecture

```
RustIteropDemo/
├── app/                          # Android app (Kotlin + Compose)
│   └── src/main/java/.../
│       ├── MainActivity.kt       # Benchmark UI with race visualization
│       └── RustBridge.kt         # JNI bridge to Rust shared library
├── rust_hello/                   # Rust library (compiled to .so via cargo-ndk)
│   ├── Cargo.toml
│   └── src/lib.rs                # JNI functions: helloFromRust, countToBillion
└── build.gradle.kts              # Auto-builds Rust before Android build
```

### How JNI Bridging Works

```
Kotlin (RustBridge.kt)          Rust (lib.rs)
─────────────────────           ─────────────────────────────────────────────
external fun countToBillion()  →  Java_com_codeitsolo_..._countToBillion()
       ↑                                        ↓
  System.loadLibrary("rust_hello")        librust_hello.so (jniLibs/)
```

1. `System.loadLibrary("rust_hello")` loads the compiled `.so` from `jniLibs/`
2. The `external` keyword tells JVM the function is native
3. JNI matches by name convention: `Java_{package}_{class}_{method}`

## 🏁 The Benchmark

Both sides count from 0 to **1,000,000,000** in a tight loop:

| | Kotlin/JVM | Rust (Native) |
|---|---|---|
| **Optimization barrier** | `@Volatile` field | `black_box(counter)` |
| **Purpose** | Prevents JIT from register-only loop | Prevents LLVM from eliminating loop |
| **Dispatcher** | `Dispatchers.Default` | `Dispatchers.Default` (JNI call) |
| **Timer** | `System.nanoTime()` | `std::time::Instant` |

### Why these barriers?

- **Without `@Volatile`**: After the first run, JVM's JIT compiler optimizes the counter to a CPU register — matching native speed and losing the comparison
- **Without `black_box`**: LLVM proves `counter == target` after the loop and eliminates it entirely (0ms!)

Both barriers add similar per-iteration overhead, keeping the comparison fair.

## 🔧 Prerequisites

- **Android Studio** with SDK 36
- **Rust** toolchain: `curl --proto '=https' --tlsv1.2 -sSf https://sh.rustup.rs | sh`
- **Android NDK** (install via SDK Manager)
- **cargo-ndk**: `cargo install cargo-ndk`
- **Rust Android targets**:
  ```bash
  rustup target add aarch64-linux-android x86_64-linux-android
  ```

## 🚀 Build & Run

```bash
# The Gradle build automatically compiles Rust before building the APK
./gradlew assembleDebug

# Or just hit Run ▶ in Android Studio
```

The `buildRustLibrary` Gradle task (in `app/build.gradle.kts`) runs `cargo ndk` automatically before `preBuild`, targeting:
- `arm64-v8a` (physical devices)
- `x86_64` (emulators)

## 📝 Adding New Rust Functions

1. **Rust** — Add function in `rust_hello/src/lib.rs`:
   ```rust
   #[unsafe(no_mangle)]
   pub extern "system" fn Java_com_codeitsolo_rustiteropdemo_RustBridge_myFunction(
       env: JNIEnv,
       _class: JClass,
   ) -> jstring {
       // ...
   }
   ```

2. **Kotlin** — Declare in `RustBridge.kt`:
   ```kotlin
   external fun myFunction(): String
   ```

3. **Build** — Gradle handles the rest automatically.

## 📄 License

This project is for educational/demo purposes.
