# Test plan

The iOS and Android staging workflows built successfully. The following device tests remain pending; successful compilation is not equivalent to a working remote session.

- [ ] Install a correctly signed build on a supported iPhone.
- [ ] Install the Android test APK on a supported Android device.
- [ ] On first launch, enter a valid HTTPS gateway under the tester's control.
- [ ] Reject HTTP, invalid addresses, embedded credentials, query strings and fragments.
- [ ] Connect and verify the remote screen, pointer and keyboard behavior.
- [ ] Exercise streaming-window navigation, reconnect and orientation changes.
- [ ] Change the endpoint to a second authorized gateway and confirm old-origin navigation is blocked.
- [ ] Verify that TLS errors are not bypassed.
- [ ] Restart the app and confirm the chosen endpoint is restored.
- [ ] Test Android full-screen mode and user-selected file uploads.
- [ ] Record device model, OS version, observed results and non-sensitive evidence.

Before public release, review third-party dependency notices, asset provenance and all contents of this new repository. Do not import the original development repository's history.
