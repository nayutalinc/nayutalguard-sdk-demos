# NayutalGuard SDK — Demo Hosts

日本語版: [README.ja.md](README.ja.md)

Two minimal host applications for the NayutalGuard SDK, one per platform. Each is
a single screen — a scan button and streaming results — showing the complete
integration story: link the artifact, inject credentials at build time, run a
scan, consume the event stream.

Both demos build against **SDK 1.17.0** and print results in **schema 1.9.0**.

The iOS demo links the **static** SDK into a framework of its own, `DemoScanKit`, and the app calls that framework: the case that INTEGRATION.md's "Linking the static XCFramework" describes. It needs Xcode 27.0 or later.

They also show how a host uses the current API: init failure, feed state, could-not-measure reasons, observations, and the optional configuration fields added in 1.8.0 (a DNS baseline, the certificate check left on, a request-header provider). New with 1.17.0: the reason `no_outside_answer`, when the DNS check gives no verdict; `certificateNamesSite`, whether a refused certificate names the site; and on iOS `refreshEnvironment`, to measure again after a network change.

| Demo | Platform | Consumes |
|---|---|---|
| [`android/demo`](android/demo/) | Android (Kotlin) | `nayutal-sdk-1.17.0.aar` in `libs/` |
| [`ios/SDKDemo`](ios/SDKDemo/) | iOS (Swift, XcodeGen) | the static `NayutalSDK.xcframework` in `Frameworks/`, linked into `DemoScanKit` |

## The artifacts

The SDK package is delivered to integrators by Nayutal, and the artifacts are also
published, with a `SHA256SUMS` file, at `https://docs.nayutalguard.com/downloads/sdk/1.17.0/`.
Verify the artifact you have against the published hashes before you use it; the
values for 1.17.0 are:

| Artifact | SHA-256 |
|---|---|
| `nayutal-sdk-1.17.0.aar` | `9f2195d5bba63cc04c23603cac10b0595aea6b2514b7d52d94b85f30533604b4` |
| `NayutalSDK-1.17.0.xcframework.zip` | `bdcfd310aa605c4884286ef53244359de5e724ca4925697b6afc0dc379faa67d` |
| `NayutalSDK-1.17.0-static.xcframework.zip` | `e07dda446a62c56a1308a881bf2954d19fe711ad9ca34ad9dc467aaaf8e1b86e` |

```bash
shasum -a 256 nayutal-sdk-1.17.0.aar NayutalSDK-1.17.0-static.xcframework.zip
```

The iOS demo uses the static zip. `NayutalSDK-1.17.0.xcframework.zip` is the dynamic
form, for an app that embeds the SDK itself (Embed & Sign).

The same table for every release is published at
**https://docs.nayutalguard.com/release-notes/**.

Full integration documentation: **https://docs.nayutalguard.com/**

## Linking the static SDK into your own framework (iOS)

The iOS demo follows these steps; its README shows each one in the demo.

1. Download `NayutalSDK-<version>-static.xcframework.zip`, with `SHA256SUMS`, from `https://docs.nayutalguard.com/downloads/sdk/<version>/`. Before you unzip it, `grep ' NayutalSDK-<version>-static.xcframework.zip$' SHA256SUMS | shasum -a 256 -c -` must print `OK`, and the value must equal the one in the release notes.
2. In your framework target, add `NayutalSDK.xcframework` under General, Frameworks and Libraries, and set it to Do Not Embed. The SDK's code is linked into your framework's binary. Embed & Sign is for the dynamic form only.
3. Do not add `NayutalSDK.xcframework` to your app target, or to any other target in the same app. The app embeds your framework (Embed & Sign) and nothing of ours.
4. A unit-test target for your framework links your framework, not the SDK. Its files may import `NayutalSDK`: Xcode finds the module among the build products, and the tests use the SDK code inside your framework. Adding the XCFramework to the test target too puts a second copy in the test process.
5. Xcode links the system frameworks the SDK needs for you; you add none of them.

Use `internal import NayutalSDK`, in either language mode, in every file of your framework that imports it, and use none of its types in your public declarations. A plain `import NayutalSDK` in another file of the same framework fails the build ("ambiguous implicit access level").

Linked statically, the SDK's code becomes part of your framework's binary, so your framework's own `PrivacyInfo.xcprivacy` must carry the SDK's entries. They go inside the file's top-level dictionary. The file belongs to your framework target (create it with Xcode's App Privacy file template), which places it at the root of your framework's bundle. The demo's is `ios/SDKDemo/Sources/PrivacyInfo.xcprivacy`; INTEGRATION.md lists the entries.

## Where to go next

Each demo's README covers prerequisites, artifact placement, hash verification,
credential injection, and run instructions:

- Android: [android/demo/README.md](android/demo/README.md)
- iOS: [ios/SDKDemo/README.md](ios/SDKDemo/README.md)

Credentials (base URL + API key) are delivered separately and are never
committed — both demos inject them at build time.

## The certificate check stays on

Neither demo turns the SDK's certificate check off. Each demo's unit test asserts
that its configuration reads `certificateCheck` true, and on every push and pull
request `scripts/check-certificate-check.mjs` rejects any demo source that passes
`certificateCheck` anything but `true`.

## Keeping the two languages in step

`README.ja.md` mirrors this file. Every code block, version, hash and link in
the Japanese README is checked against the English one on every push and pull
request (`scripts/check-readme-drift.mjs`), and the Japanese file carries a pin
to the exact English revision it was translated from. A change to an English
README lands together with its Japanese twin, in the same commit.
