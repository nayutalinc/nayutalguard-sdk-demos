# NayutalGuard SDK — iOS demo

日本語版: [README.ja.md](README.ja.md)

A minimal host app showing an end-to-end SDK integration: it gathers device
facts, hands them to the SDK, and renders the findings. The integration is the
point, not the app.

It links the **static** SDK into a framework of its own, `DemoScanKit`
(`Sources/`), and the app (`App/`) calls that framework: the case that
INTEGRATION.md's "Linking the static XCFramework" describes. The app never
imports, links or embeds the SDK.

This project is **standalone**. It consumes the shipped XCFramework the same way
you will, so what builds here is what builds for you.

## Prerequisites

- Xcode 27.0 or later, for either form of the SDK (deployment target iOS 16.0)
- [XcodeGen](https://github.com/yonaskolb/XcodeGen) — `brew install xcodegen`

The Xcode project is generated from `project.yml` rather than committed, so
there is no stale `.pbxproj` to merge.

## 1. Get the SDK artifact

The demo uses the static form, `NayutalSDK-1.19.0-static.xcframework.zip`. It comes from one of three places, and the bytes are the same:

- the SDK package Nayutal handed you with your integration,
- `https://docs.nayutalguard.com/downloads/sdk/1.19.0/`, with its `SHA256SUMS`, or
- the assets of the **sdk-v1.19.0** GitHub release, if your integration includes
  access to the `nayutalguard` repository (the page is not public):

```text
https://github.com/nayutalinc/nayutalguard/releases/tag/sdk-v1.19.0
```

Either way, verify the file against the published hash table in step 2 before
embedding it.

## 2. Verify it before you use it

The release notes publish a SHA-256 for every artifact. Check the file you
downloaded against the value on that page, and against `SHA256SUMS` if you
downloaded it from the documentation site:

```bash
shasum -a 256 NayutalSDK-1.19.0-static.xcframework.zip
grep ' NayutalSDK-1.19.0-static.xcframework.zip$' SHA256SUMS | shasum -a 256 -c -
```

Expected for `NayutalSDK-1.19.0-static.xcframework.zip`:

```text
391d1daa3c5cdabb74d8a3d9ce266afe2a2d6d7a9837e80b619782d5339160f6
```

If it does not match, stop and tell us. Do not build against it.

## 3. Drop it in

```bash
mkdir -p Frameworks
unzip NayutalSDK-1.19.0-static.xcframework.zip -d Frameworks/
```

You should end up with `Frameworks/NayutalSDK.xcframework`. That path is
gitignored on purpose: the artifact is downloaded and verified, never committed.

## How the demo links the static SDK

These are INTEGRATION.md's steps; `project.yml` and `Sources/` carry them out.

- In your framework target, add `NayutalSDK.xcframework` under General, Frameworks and Libraries, and set it to Do Not Embed. The SDK's code is linked into your framework's binary. Embed & Sign is for the dynamic form only. Here: the `DemoScanKit` target lists the xcframework with `embed: false`.
- Do not add `NayutalSDK.xcframework` to your app target, or to any other target in the same app. The app embeds your framework (Embed & Sign) and nothing of ours. Here: the `SDKDemo` target depends on `DemoScanKit` only.
- A unit-test target for your framework links your framework, not the SDK. Its files may import `NayutalSDK`: Xcode finds the module among the build products, and the tests use the SDK code inside your framework. Adding the XCFramework to the test target too puts a second copy in the test process. Here: `SDKDemoTests` links `DemoScanKit` and imports `NayutalSDK`.
- Xcode links the system frameworks the SDK needs for you; you add none of them.
- Use `internal import NayutalSDK`, in either language mode, in every file of your framework that imports it, and use none of its types in your public declarations. A plain `import NayutalSDK` in another file of the same framework fails the build ("ambiguous implicit access level"). Here: both files in `Sources/`; the app sees `DemoScan` and strings only.
- Linked statically, the SDK's code becomes part of your framework's binary, so your framework's own `PrivacyInfo.xcprivacy` must carry the SDK's entries. They go inside the file's top-level dictionary. The file belongs to your framework target (create it with Xcode's App Privacy file template), which places it at the root of your framework's bundle. Here: `Sources/PrivacyInfo.xcprivacy`, copied from INTEGRATION.md.

An app that embeds the SDK itself uses the dynamic form, `NayutalSDK-1.19.0.xcframework.zip`, with Embed & Sign in the app target; INTEGRATION.md's iOS section covers it.

## 4. Supply your API key

Credentials live in `Secrets.xcconfig`, which is gitignored. Copy the example
and fill it in:

```bash
cp Secrets.xcconfig.example Secrets.xcconfig
```

Then edit it:

```xcconfig
NAYUTAL_BASE_URL = https:/$()/<base-url-you-received>/
NAYUTAL_API_KEY = your-key-here
```

Use `https://api.nayutalguard.com/`, the production host, or the test host
Nayutal gives you. SDK 1.19.0 accepts no other host.

The `$()` in the URL is not a typo — it stops Xcode from reading `//` as the
start of a comment. The values flow into `Info.plist` at build time and are read
at launch, so the key never appears in source.

## 5. Generate, build, run

```bash
xcodegen generate
open SDKDemo.xcodeproj
```

Then pick a simulator and hit Run. From the command line:

```bash
xcodegen generate
xcodebuild -project SDKDemo.xcodeproj -scheme SDKDemo \
  -destination 'generic/platform=iOS Simulator' build
```

To build for one specific simulator instead, name a device you actually have
(`xcrun simctl list devices available`) rather than assuming a model:

```bash
xcodebuild -project SDKDemo.xcodeproj -scheme SDKDemo \
  -destination 'platform=iOS Simulator,name=iPhone 17' build
```

Tap **Run Scan**. The result block starts with the schema the SDK returned —
`schema 1.11.0` for this release — followed by one section per mechanism. On iOS
the trust-store check (D7) reports `SKIPPED`: the platform provides no
trust-store enumeration, and the SDK says so rather than guessing.

The demo also shows the host side of the current API: a missing key surfaces as `NayutalConfigurationError` and no scan runs, `feeds` reports each feed's state, findings that did not measure show their status and reason (a D2 check held behind a sign-in page reports `captive_portal`), `observations` such as `weak_key:<host>` are printed without changing any severity, and a host `SDKActiveVpnProbe` implements `vpnReading()` so a read that fails answers `.unknown`, never `.noVpn`.

New with SDK 1.19.0, in `Sources/DemoScan.swift`:

- The sites the DNS check (D2) looks up are public, so a private address for one of them is wrong. When encrypted DNS or Nayutal's server answered in the same scan, each such site is now a `private_redirect:<domain>` threat of its own; at a score of 80 or more there is one Critical threat, and its codes name these sites. When only a site's certificate showed that the network leads outside, and the score is under 80, D2 reads `UNAVAILABLE` with the reason `private answer not proved` instead. The demo shows it as "could not check", neither a threat nor a pass, and prints what the check saw as observations (`findingText`).

The fields that SDK 1.18.0 and 1.19.0 add for Android (`tunnels`, `exitOperator`, `networkHeld`, `coverage`) are always `nil` on iOS. The malware and smishing checks do not exist on iOS: a call for either returns `SKIPPED` with the reason `not_supported_on_ios`.

Since SDK 1.17.0, all in `Sources/DemoScan.swift`:

- A DNS check (D2) in a scan that got no answer from outside the network reads `UNAVAILABLE` with the reason `no_outside_answer`. The demo shows it as "could not check", neither a threat nor a pass, and prints what the check saw as observations. This finding can arrive up to 20 seconds after the scan starts.
- A certificate threat (D3) says whether the refused certificate names the site, in `certificateNamesSite`. The demo prints all three values. `nil` means that the certificate's names could not be read: treat it as a certificate that names the site, never as `false`.
- The demo passes `refreshEnvironment`, so a network change during a scan is followed by one more measurement on the new network. The closure reads every value again and answers within the 2 seconds the SDK allows. The scan then shows a second network line, and the result's network is that one. Without the option, the findings the change withdrew read `network_changed`.

Its SDK configuration, in `Sources/DemoSdkConfig.swift`, also writes out the three optional fields added in 1.8.0: `dnsBaseline` at the SDK's built-in values, `certificateCheck` left on, and a `requestHeaders` provider that adds one fixed test header, `X-Demo-Client`, to the SDK's calls to the base URL. The network section prints the DNS baseline each scan used. Naming a baseline differs from leaving the field unset in one way: a named server that is the phone's own DNS server is not queried in that scan.

The demo never turns the certificate check off. Its unit test (the `SDKDemoTests` target) asserts that, and CI rejects any demo source that passes `certificateCheck` anything but `true` (`scripts/check-certificate-check.mjs`):

```bash
xcodebuild -project SDKDemo.xcodeproj -scheme SDKDemo \
  -destination 'platform=iOS Simulator,name=iPhone 17' test
```

## Signing

`project.yml` leaves `DEVELOPMENT_TEAM` empty. A **simulator** build needs no
team and no signing identity, so the steps above work on any Mac as they are.
To run on a **physical device**, set `DEVELOPMENT_TEAM` in `project.yml` to your
own Apple team ID and run `xcodegen generate` again; Xcode then signs the app
with your team's development certificate.
