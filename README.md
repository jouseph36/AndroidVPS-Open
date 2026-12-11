# AndroidVPS-Open

An early-stage open-source mobile client for accessing your own remote Android environment through an existing HTTPS web gateway. Native clients are implemented with Swift/WKWebView (iOS) and Java/WebView (Android).

## What it does

- Lets you enter and save the HTTPS address of your remote-access gateway locally on the device.
- Provides reconnection and same-origin streaming-window handling.
- Supports mobile layouts, including Android full-screen mode and user-selected file uploads.
- Contains no preconfigured private server address.

AndroidVPS-Open is a client, not a cloud provider, VPN, or standalone RDP/VNC implementation. You need your own authorized server, compatible web gateway, valid TLS certificate and any required network or VPN access.

## Getting started

1. Run the appropriate build workflow in the repository's Actions tab.
2. Download and unzip the build artifact.
3. For iOS 16 or later, sign the unsigned IPA using a valid Apple signing method before installation. For Android 7 or later, install the test-signed APK. A stable release signing key will be needed for in-place upgrades and distribution.
4. Launch the application, enter your own gateway URL (for example, `https://server.example.com` as a placeholder), and connect. Use the settings control to update the address.

GitHub Actions build artifacts have limited retention; this project does not currently provide an app-store release or hosted server.

## Source layout

- `ios/App.swift` — iOS client.
- `android/src/com/jouseph/androidvps/MainActivity.java` — Android client.
- `assets/generate_icon.py` — shared launcher icon generator.
- `.github/workflows/` — build and packaging workflows.

## Development status

Early-stage development. The staging versions of both clients compiled successfully, but updated endpoint configuration and real remote-access sessions still need device testing. No native Windows or macOS remote-access implementation is currently provided.

See [the test plan](docs/TESTING.md) and [the roadmap](docs/ROADMAP.md).

## Contributing and security

Contributions and reproducible bug reports are welcome once the repository is public. Use only authorized test systems. Do not include private URLs, credentials, signing keys, session cookies or identifying logs in reports, screenshots or commits. See [security guidance](SECURITY.md).

## License

MIT — see [LICENSE](LICENSE).
