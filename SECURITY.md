# Security and privacy

- **No network access.** `AndroidManifest.xml` requests no permissions at all, including `INTERNET`. There are no analytics or telemetry SDKs.
- **Receipts stay private.** Photos come in through the system photo picker (`PickVisualMedia`) and are copied into the app's private storage, so no gallery or storage permission is needed.
- **Backups go through the system file picker.** Export and restore use the Storage Access Framework rather than broad storage access.
- **UPI never moves money for you.** SplitSheet only builds a `upi://pay` link or QR code. The payment happens in your UPI app, and opening it never marks an expense as settled on its own.

## Reporting a vulnerability

Please use GitHub's private vulnerability reporting on this repository, or open an issue without exploit details and ask for a private contact.
