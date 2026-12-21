<!-- en-source: README.md sha256:7c1f7dfbff5c2eecaa18bfe8ed176bd0e7fee7d784dc1e586a731b4bec294459 -->
# NayutalGuard SDK — デモホスト

English: [README.md](README.md)

> この日本語版は英語版（README.md）から翻訳したものです。英語版が正本です。コード、パス、バージョン、ハッシュ値、リンク先が英語版と同一であることを CI が検証しています。

NayutalGuard SDK を組み込んだ最小限のホストアプリケーションを、プラットフォームごとに 1 つずつ用意しています。いずれも画面は 1 つ（スキャンボタンと、順次届く結果の表示）で、組み込みの全体像を示します。成果物をリンクする、ビルド時に認証情報を注入する、スキャンを実行する、イベントストリームを受け取る、という流れです。

どちらのデモも **SDK 1.18.0** に対してビルドし、結果は **スキーマ 1.10.0** で表示します。

iOS デモは**静的** SDK を独自のフレームワーク `DemoScanKit` にリンクし、アプリはそのフレームワークを呼び出します。INTEGRATION.md の「Linking the static XCFramework」が説明している構成です。Xcode 27.0 以降が必要です。

現行 API のホスト側の使い方（初期化の失敗、フィードの状態、測定できなかった理由、observations、1.8.0 で追加された任意の設定項目：DNS の基準、有効のままの証明書チェック、リクエストヘッダープロバイダー）も示します。1.18.0 で新しく加わったのは、Android の 2 点です。DNS チェックが VPN の内側のアプリについて判定できないときの理由 `host outside the VPN` と、オンになっている VPN の情報を結果に加える設定 `describeOwnVpn` です。1.17.0 で加わったのは、DNS チェックが判定を出さないときの理由 `no_outside_answer`、拒否した証明書がサイトの名前を含むかどうかを示す `certificateNamesSite`、そして iOS でネットワークが変わった後にもう一度測定する `refreshEnvironment` です。

| デモ | プラットフォーム | 組み込む成果物 |
|---|---|---|
| [`android/demo`](android/demo/) | Android（Kotlin） | `libs/` に置いた `nayutal-sdk-1.18.0.aar` |
| [`ios/SDKDemo`](ios/SDKDemo/) | iOS（Swift、XcodeGen） | `Frameworks/` に置いた静的な `NayutalSDK.xcframework`（`DemoScanKit` にリンク） |

## 成果物

SDK パッケージは Nayutal からお客様にお渡しします。成果物は `SHA256SUMS` ファイルとともに `https://docs.nayutalguard.com/downloads/sdk/1.18.0/` でも公開しています。使う前に、手元の成果物を公開されているハッシュ値と照合してください。1.18.0 の値は次のとおりです。

| 成果物 | SHA-256 |
|---|---|
| `nayutal-sdk-1.18.0.aar` | `d48ea3035fe6b55f4de08cab17b78defd03c43624021db7c1f1cede09ec81e0c` |
| `NayutalSDK-1.18.0.xcframework.zip` | `97cacf46c121e1d85adf6e06102e792e700adca22f50fa3ebc51b6452119f320` |
| `NayutalSDK-1.18.0-static.xcframework.zip` | `53314e34dcf580bde84fcdda90615ab05f7800fcd46777f5a7c9afeba67f355c` |

```bash
shasum -a 256 nayutal-sdk-1.18.0.aar NayutalSDK-1.18.0-static.xcframework.zip
```

iOS デモは静的形式の zip を使います。`NayutalSDK-1.18.0.xcframework.zip` は動的形式で、SDK をアプリ自身に埋め込む場合（Embed & Sign）に使います。

各リリースの同じ一覧表は次のページで公開しています。
**https://docs.nayutalguard.com/ja/release-notes/**

組み込みに関する全体のドキュメント: **https://docs.nayutalguard.com/ja/**

## 静的 SDK を独自のフレームワークにリンクする（iOS）

iOS デモはこの手順に従っています。各手順がデモのどこにあるかは、デモの README で示しています。

1. `NayutalSDK-<version>-static.xcframework.zip` と `SHA256SUMS` を `https://docs.nayutalguard.com/downloads/sdk/<version>/` からダウンロードします。展開する前に、`grep ' NayutalSDK-<version>-static.xcframework.zip$' SHA256SUMS | shasum -a 256 -c -` が `OK` と表示し、その値がリリースノートの値と一致することを確認してください。
2. フレームワークのターゲットで、General の Frameworks and Libraries に `NayutalSDK.xcframework` を追加し、Do Not Embed に設定します。SDK のコードはフレームワークのバイナリにリンクされます。Embed & Sign は動的形式専用です。
3. `NayutalSDK.xcframework` をアプリのターゲットにも、同じアプリに含まれる他のターゲットにも追加しないでください。アプリはお客様のフレームワークを埋め込み（Embed & Sign）、私たちのものは何も埋め込みません。
4. フレームワークの単体テストのターゲットは、SDK ではなくお客様のフレームワークをリンクします。そのファイルは `NayutalSDK` を import できます。Xcode はビルド成果物の中からモジュールを見つけ、テストはフレームワークの中の SDK のコードを使います。テストのターゲットにも XCFramework を追加すると、テストのプロセスに 2 つ目のコピーが入ります。
5. SDK が必要とするシステムフレームワークは Xcode がリンクします。お客様が追加するものはありません。

フレームワークの中で SDK を import するすべてのファイルで、どちらの言語モードでも `internal import NayutalSDK` を使い、公開する宣言には SDK の型を使わないでください。同じフレームワークの別のファイルに通常の `import NayutalSDK` があると、ビルドが失敗します（"ambiguous implicit access level"）。

静的にリンクすると SDK のコードはお客様のフレームワークのバイナリの一部になるため、フレームワーク自身の `PrivacyInfo.xcprivacy` に SDK の項目を含める必要があります。項目はファイルの最上位の辞書の中に入れます。ファイルはフレームワークのターゲットに属し（Xcode の App Privacy ファイルテンプレートで作成します）、フレームワークのバンドルの直下に置かれます。このデモのファイルは `ios/SDKDemo/Sources/PrivacyInfo.xcprivacy` で、項目は INTEGRATION.md に載っています。

## 次に読むもの

各デモの README に、前提条件、成果物の配置、ハッシュ値の検証、認証情報の注入、実行手順を記載しています。

- Android: [android/demo/README.ja.md](android/demo/README.ja.md)
- iOS: [ios/SDKDemo/README.ja.md](ios/SDKDemo/README.ja.md)

認証情報（ベース URL と API キー）は成果物とは別にお渡しし、リポジトリには決してコミットしません。どちらのデモもビルド時に注入します。

## 証明書チェックは有効のまま

どちらのデモも SDK の証明書チェックを無効にしません。各デモの単体テストが、設定の `certificateCheck` が true であることを確認します。また push と pull request のたびに、`certificateCheck` に `true` 以外を渡すデモのソースを `scripts/check-certificate-check.mjs` が拒否します。

## 2 つの言語を揃えておく仕組み

`README.ja.md` はこのファイルの日本語版です。日本語版のコードブロック、バージョン、ハッシュ値、リンク先は、push と pull request のたびに英語版と照合されます（`scripts/check-readme-drift.mjs`）。また日本語版には、翻訳元となった英語版の正確な版を示すピンが含まれています。英語版 README の変更は、日本語版の変更と同じコミットで行います。
