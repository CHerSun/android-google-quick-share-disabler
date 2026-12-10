# Security policy

`quick-share-keeper.apk` runs on a phone with the permission to change secure settings, so install only a copy you know is genuine. Releases are built by this project's release workflow on GitHub and carry a signed provenance attestation:

```console
$ gh attestation verify quick-share-keeper.apk --repo CHerSun/android-google-quick-share-disabler
```

The app is six files in [src/local/quicksharekeeper/](src/local/quicksharekeeper/), with no network permission. It changes one secure setting and nothing else on the phone. It does not root the phone and changes nothing outside its own setting.

To report a vulnerability, open the repository's **Security** tab and choose **Report a vulnerability**. Usage questions and "the card is still there" reports are better as ordinary issues.
