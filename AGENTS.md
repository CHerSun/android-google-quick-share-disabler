# For agents working on this repository

This file is about changing the project. If a user asked you to keep the Quick Share card out of their phone's share sheet, use [docs/agent-install.md](docs/agent-install.md) instead. How the workaround was found is in [docs/agent-research.md](docs/agent-research.md).

- Build with `ANDROID_HOME=<sdk> ./build.sh`. It needs a JDK and the Android build-tools 35.0.0 and platform 35; no Gradle. The result is `build/quick-share-keeper.apk`, signed with a throwaway key unless `KEYSTORE` and `KEYSTORE_PASSWORD` point to a keystore.
- The app is six files in `src/local/quicksharekeeper/`, plus `AndroidManifest.xml`. It changes a secure setting on other people's phones. Test any change there or in `build.sh` on a real phone before it is released.
- A release is made by pushing a `v<version>` tag. `.github/workflows/build.yml` builds, attests and publishes it; nothing is built or uploaded from a developer's machine. The signing key is in the repository's secrets.
- Keep the documentation short and aimed at who reads it: the README at end users, the runbooks at agents.
