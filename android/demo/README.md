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

`nayutal-sdk-1.19.0.aar` comes from one of two places, and the bytes are the same:

- the SDK package Nayutal handed you with your integration (the usual path), or
- the assets of the **sdk-v1.19.0** GitHub release, if your integration includes
  access to the `nayutalguard` repository (the page is not public):

```text
https://github.com/nayutalinc/nayutalguard/releases/tag/sdk-v1.19.0
```

Either way, verify the file against the published hash table in step 2 before
embedding it.

## 2. Verify it before you use it

The release notes publish a SHA-256 for every artifact. Check the file you
downloaded against the value on that page:

```bash
shasum -a 256 nayutal-sdk-1.19.0.aar
```

Expected for `nayutal-sdk-1.19.0.aar`:

```text
30d08f07b05c2046d73e361a7722f3d78f44ffe2e6686467099eb62175769928
```

If it does not match, stop and tell us. Do not build against it.

## 3. Drop it in

```bash
mkdir -p libs
cp /path/to/nayutal-sdk-1.19.0.aar libs/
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
test host Nayutal gives you, override it the same way. SDK 1.19.0 accepts no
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
`schema 1.11.0` for this release — followed by one section per mechanism.

The demo also shows the host side of the current API: a missing key surfaces as `NayutalConfigurationException` and no scan runs, `feeds` reports each feed's state, findings that did not measure show their status and reason (a D2 check held behind a sign-in page reports `captive_portal`), and `observations` such as `weak_key:<host>` are printed without changing any severity.

New with SDK 1.19.0:

- The sites the DNS check (D2) looks up are public, so a private address for one of them is wrong. When encrypted DNS or Nayutal's server answered in the same scan, each such site is now a `private_redirect:<domain>` threat of its own; at a score of 80 or more there is one Critical threat, and its codes name these sites. When only a site's certificate showed that the network leads outside, and the score is under 80, D2 reads `UNAVAILABLE` with the reason `private answer not proved` instead. The demo shows it as "could not check", neither a threat nor a pass, and prints what the check saw as observations (`FindingText.kt`).
- The SDK has two checks of the phone itself, for known malware (`D5`) and for known bad links in SMS (`D6`). Both are off until an app asks for them. This demo asks for neither and does not declare `READ_SMS`; the `QUERY_ALL_PACKAGES` in its manifest is for the VPN app check and starts no malware check. The guide has the examples: **https://docs.nayutalguard.com/malware-and-smishing/**

Since SDK 1.18.0:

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
