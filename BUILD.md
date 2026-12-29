# Build E-VPN 0.1.2

Run the PowerShell scripts from a local checkout on Windows with a JDK 21, Python 3, .NET Framework 4.8 and the Windows SDK components below. Outputs go to dist. The website directory is separate.

## Windows

Run `./src/build-windows.ps1`. The C# compiler embeds the WPF markup and the app icon. Set EVPN_RUN_TESTS to 1 on an authorized test machine to run the window render and status parser assertions during compilation.

## Android

Use Android SDK Build Tools 35.0.0 in tooling/bt/android-15 and API 35 in tooling/platform/android-35. Extract [WireGuard tunnel 1.0.20260102](https://repo.maven.apache.org/maven2/com/wireguard/android/tunnel/1.0.20260102/) into tooling/tunnel, with classes.jar and jni directly below that directory. The AAR used here has SHA-256 `2b9c16db026496123e4db695d26d03d1958a201096c7c4c89b21077dc70f3119`.

Set EVPN_STORE_PASS in your build environment using a private random password. Run `./src/build-android.ps1`. The script generates a local evpn.p12 for the first build. Keep the key and password backed up securely and outside version control. A separately signed build cannot update a build from another key. The preview signing certificate SHA-256 is `128108b35ef07870d76c23e41becc8d3e7d2f38d2746bca8f83e084532a79f6d`.

The direct D8 build uses ArraySet.java for the one empty set constructor used by the pinned backend. Reassess this adapter when upgrading the dependency. Only libwg-go.so is packaged for the two supported architectures. See src/NOTICE.txt.

## Release checks

Validate apksigner and alignment, profile import, rejection of malformed input, permission denial, actual peer handshake, split routes, DNS and IPv6. Test Windows with WARP missing, registered, connected and disconnected. Confirm that the preview shows no false successful connection when the provider is unreachable. Recompute both checksums when updating downloads.

## App icons

The circular EL monogram master is in src/EL-Ring.png. Run `java Mark.java` from src with JDK 21 to regenerate the ten Windows icon sizes, shared app image and browser icon. Copy relay.png to website/mark.png and favicon-48.png to website/ring-48.png when changing artwork.
