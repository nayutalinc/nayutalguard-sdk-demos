# NayutalGuard SDK — Android demo

日本語版: [README.ja.md](README.ja.md)

A minimal host app showing an end-to-end SDK integration: it gathers device
facts, hands them to the SDK, and renders the findings. Stock widgets, one
activity, no UI framework — the integration is the point, not the app.

This project is **standalone**. It consumes the shipped SDK artifact the same
way you will, so what builds here is what builds for you.

## Prerequisites

- JDK 17
- Android SDK with API 35 (`compileSdk = 35`, `minSdk = 26`)
- `ANDROID_HOME` set to your SDK location, or open the folder in Android Studio,
  which sets it for you

Gradle itself is vendored — use the included `./gradlew`, no separate install.

## 1. Get the SDK artifact

`nayutal-sdk-1.18.0.aar` comes from one of two places, and the bytes are the same:

- the SDK package Nayutal handed you with your integration (the usual path), or
- the assets of the **sdk-v1.18.0** GitHub release, if your integration includes
  access to the `nayutalguard` repository (the page is not public):

```text
https://github.com/nayutalinc/nayutalguard/releases/tag/sdk-v1.18.0
```

Either way, verify the file against the published hash table in step 2 before
embedding it.

## 2. Verify it before you use it

The release notes publish a SHA-256 for every artifact. Check the file you
downloaded against the value on that page:

```bash
shasum -a 256 nayutal-sdk-1.18.0.aar
```

Expected for `nayutal-sdk-1.18.0.aar`:

```text
d48ea3035fe6b55f4de08cab17b78defd03c43624021db7c1f1cede09ec81e0c
```

If it does not match, stop and tell us. Do not build against it.

## 3. Drop it in

```bash
mkdir -p libs
cp /path/to/nayutal-sdk-1.18.0.aar libs/
```

`libs/*.aar` is gitignored on purpose: the artifact is downloaded and verified,
never committed.

## 4. Supply your API key

The key is injected at build time and never written to source:

```bash
./gradlew assembleDebug -PNAYUTAL_API_KEY=your-key-here
```

For repeated builds, put it in `~/.gradle/gradle.properties` (outside this
project, so it cannot be committed by accident):

```properties
NAYUTAL_API_KEY=your-key-here
```

The endpoint defaults to production, `https://api.nayutalguard.com/`. To use the
test host Nayutal gives you, override it the same way. SDK 1.18.0 accepts no
other host:

```bash
-PNAYUTAL_BASE_URL=https://<base-url-you-received>/
```

## 5. Build and run

```bash
./gradlew assembleDebug -PNAYUTAL_API_KEY=your-key-here
./gradlew installDebug  -PNAYUTAL_API_KEY=your-key-here   # device/emulator attached
```

Then launch **Nayutal SDK Demo** from the launcher, or:

```bash
adb shell am start -n com.nayutal.sdkdemo/.MainActivity
```

Tap **Run Scan**. The result block starts with the schema the SDK returned —
`schema 1.10.0` for this release — followed by one section per mechanism.

The demo also shows the host side of the current API: a missing key surfaces as `NayutalConfigurationException` and no scan runs, `feeds` reports each feed's state, findings that did not measure show their status and reason (a D2 check held behind a sign-in page reports `captive_portal`), and `observations` such as `weak_key:<host>` are printed without changing any severity.

New with SDK 1.18.0:

- With a VPN on, a DNS check (D2) that finds no hijack reads `UNAVAILABLE` with the reason `host outside the VPN` when this app is not inside the VPN, or when that cannot be read. The demo shows it as "could not check", neither a threat nor a pass (`FindingText.kt`).
- `DemoSdkConfig.kt` turns on `describeOwnVpn`, which is off by default. The VPN check (D1) then lists the VPNs that are on (`tunnels`), the exit-point check (D4) names the exit's network operator (`exitOperator`), and the network section shows `networkHeld`. Decide nothing from the VPN lines unless `networkHeld` is `true`. The demo leaves the VPN's addresses, DNS servers and proxy off the screen.

Since SDK 1.17.0, both in `FindingText.kt`:

- A DNS check (D2) in a scan that got no answer from outside the network reads `UNAVAILABLE` with the reason `no_outside_answer`. The demo shows it as "could not check", neither a threat nor a pass, and prints what the check saw as observations. This finding can arrive up to 20 seconds after the scan starts.
- A certificate threat (D3) says whether the refused certificate names the site, in `certificateNamesSite`. The demo prints all three values. `null` means that the certificate's names could not be read: treat it as a certificate that names the site, never as `false`.

Its SDK configuration, in `DemoSdkConfig.kt`, also writes out the three optional fields added in 1.8.0: `dnsBaseline` at the SDK's built-in values, `certificateCheck` left on, and a `requestHeaders` provider that adds one fixed test header, `X-Demo-Client`, to the SDK's calls to the base URL and the feed URL. The network section prints the DNS baseline each scan used. Naming a baseline differs from leaving the field unset in one way: a named server that is the phone's own DNS server is not queried in that scan.

The demo never turns the certificate check off. Its unit test asserts that, and CI rejects any demo source that passes `certificateCheck` anything but `true` (`scripts/check-certificate-check.mjs`):

```bash
./gradlew testDebugUnitTest
```

## Upgrading the SDK

A bare `.aar` carries no dependency metadata, so this project declares the SDK's
dependencies itself (see the `dependencies` block). When you move to a newer
artifact, re-check that list against the SDK's release notes.

Those dependencies do not all fail the same way, which is worth knowing before
you trust a green build:

- **Runtime** dependencies (okhttp, coroutines) are the dangerous ones. Leave one
  out and the app compiles perfectly cleanly, then dies with
  `NoClassDefFoundError` the first time it scans.
- **Compile-time** dependencies (`androidx.annotation`) fail immediately and
  visibly at build time. Its annotations are CLASS-retention, so the VM never
  loads them and they cannot cause a runtime failure.

So a successful build does not tell you the list is complete. Launch the app and
run a scan after any SDK upgrade.
