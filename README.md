# CloudStream Extensions

[![Build](https://github.com/RyDEOP/my-cloudstream-plugins/actions/workflows/build.yml/badge.svg)](https://github.com/RyDEOP/my-cloudstream-plugins/actions/workflows/build.yml)

A personal collection of [CloudStream](https://github.com/recloudstream/cloudstream) extensions built and published automatically via GitHub Actions.

---

## Install in CloudStream

1. Open **CloudStream** on your device.
2. Go to **Settings → Extensions → Add Repository**.
3. Paste the repository URL below and tap **Add**:
   ```text
   https://raw.githubusercontent.com/RyDEOP/my-cloudstream-plugins/master/repo.json
   ```
4. Open **RyDEOP Plugins** and install the extension(s) you want.

---

## Extensions

| Extension | Description | Type | Language | Status |
| --- | --- | --- | --- | --- |
| **LiveTVProvider** | Live TV & Radio channel list (11 channels) | Live | `en` | Active |

*(Note: Enable **Live** in CloudStream's Home/Search media filter to browse live TV providers.)*

---

## Building Locally

### Prerequisites
- JDK 17 or 21 (`JAVA_HOME` configured)
- Android SDK (`ANDROID_HOME` configured)

### Build `.cs3` packages
- **Windows:**
  ```powershell
  .\gradlew.bat LiveTVProvider:make
  ```
- **Linux / macOS:**
  ```bash
  ./gradlew LiveTVProvider:make
  ```

Compiled `.cs3` packages are written to `<Provider>/build/<Provider>.cs3`.

### Deploy to a connected Android device via ADB
1. Enable **USB Debugging** on your device.
2. On Android 11+, grant CloudStream **All files access** (**Settings → Apps → Special app access → All files access**), or via ADB:
   ```bash
   adb shell appops set --uid PACKAGE_NAME MANAGE_EXTERNAL_STORAGE allow
   ```
   *(Replace `PACKAGE_NAME` with `com.lagradost.cloudstream3`, `com.lagradost.cloudstream3.prerelease`, or `com.lagradost.cloudstream3.prerelease.debug`.)*
3. Push the extension:
   ```powershell
   .\gradlew.bat LiveTVProvider:deployWithAdb
   ```

---

## Credits

Built on the [recloudstream/TestPlugins](https://github.com/recloudstream/TestPlugins) template and CloudStream Gradle plugin.
