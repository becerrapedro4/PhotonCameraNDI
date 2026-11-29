# NDI SDK headers

`include/` contains the C API headers (`Processing.NDI.*.h`) of the NDI SDK.
They are MIT licensed (see `LICENSE`, copyright NewTek / Vizrt NDI AB) and are
vendored here so the JNI bridge (`../ndi_send_jni.cpp`) can be compiled.

The runtime library **`libndi.so` is proprietary and is NOT versioned in this
repository**. `CMakeLists.txt` imports it as the `ndi` target from:

```
app/src/main/jniLibs/<abi>/libndi.so
```

Only `arm64-v8a` is packaged (see `abiFilters` in `app/build.gradle.kts`). To
build from a fresh clone, copy the library from the NDI SDK for Android (or
from an NDI-enabled app you are licensed to use):

```bash
mkdir -p app/src/main/jniLibs/arm64-v8a
cp <ndi-sdk>/lib/arm64-v8a/libndi.so app/src/main/jniLibs/arm64-v8a/
```

Without that file the native build fails when linking the `ndi` imported
target. Redistributing the runtime is governed by the NDI SDK license, which is
why it is kept out of git (see `.gitignore`).

NDI(R) is a registered trademark of Vizrt NDI AB.
