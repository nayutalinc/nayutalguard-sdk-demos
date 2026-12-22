<!-- en-source: ios/SDKDemo/README.md sha256:91b6c2e1e629e6a0ac3de9fb5bc5125c26eb46dde492c116e24f577e95b9b8f7 -->
# NayutalGuard SDK — iOS デモ

English: [README.md](README.md)

> この日本語版は英語版（README.md）から翻訳したものです。英語版が正本です。コード、パス、バージョン、ハッシュ値、リンク先が英語版と同一であることを CI が検証しています。

SDK を組み込む一連の流れを示す最小限のホストアプリです。端末の情報を集め、SDK に渡し、検出結果を表示します。主役は組み込みであってアプリではありません。

**静的** SDK を独自のフレームワーク `DemoScanKit`（`Sources/`）にリンクし、アプリ（`App/`）はそのフレームワークを呼び出します。INTEGRATION.md の「Linking the static XCFramework」が説明している構成です。アプリは SDK を import も、リンクも、埋め込みもしません。

このプロジェクトは**単独で**ビルドできます。お客様と同じ方法で、出荷済みの XCFramework を組み込んでいます。ここでビルドできるものは、お客様の環境でもビルドできます。

## 前提条件

- Xcode 27.0 以降。SDK のどちらの形式でも同じです（デプロイメントターゲットは iOS 16.0）
- [XcodeGen](https://github.com/yonaskolb/XcodeGen) — `brew install xcodegen`

Xcode プロジェクトはコミットせず、`project.yml` から生成します。古い `.pbxproj` をマージする必要はありません。

## 1. SDK の成果物を入手する

デモは静的形式 `NayutalSDK-1.19.0-static.xcframework.zip` を使います。入手先は次の 3 つのいずれかで、内容は同じバイト列です。

- 組み込みの際に Nayutal からお渡しした SDK パッケージ
- `https://docs.nayutalguard.com/downloads/sdk/1.19.0/`（`SHA256SUMS` も同じ場所にあります）
- **sdk-v1.19.0** の GitHub リリースのアセット。お客様の組み込みに `nayutalguard` リポジトリへのアクセスが含まれている場合に利用できます（このページは公開されていません）。

```text
https://github.com/nayutalinc/nayutalguard/releases/tag/sdk-v1.19.0
```

いずれの場合も、組み込む前に手順 2 で公開されているハッシュ値の一覧表と照合してください。

## 2. 使う前に検証する

リリースノートには成果物ごとに SHA-256 を掲載しています。ダウンロードしたファイルをそのページの値と照合してください。ドキュメントサイトからダウンロードした場合は `SHA256SUMS` とも照合してください。

```bash
shasum -a 256 NayutalSDK-1.19.0-static.xcframework.zip
grep ' NayutalSDK-1.19.0-static.xcframework.zip$' SHA256SUMS | shasum -a 256 -c -
```

`NayutalSDK-1.19.0-static.xcframework.zip` の期待値:

```text
391d1daa3c5cdabb74d8a3d9ce266afe2a2d6d7a9837e80b619782d5339160f6
```

一致しない場合は作業を止めて、私たちにご連絡ください。その成果物に対してビルドしないでください。

## 3. 配置する

```bash
mkdir -p Frameworks
unzip NayutalSDK-1.19.0-static.xcframework.zip -d Frameworks/
```

`Frameworks/NayutalSDK.xcframework` ができていれば完了です。このパスは意図的に gitignore しています。成果物はダウンロードして検証するものであり、コミットするものではありません。

## デモが静的 SDK をリンクする方法

INTEGRATION.md の手順です。`project.yml` と `Sources/` がこれを実行しています。

- フレームワークのターゲットで、General の Frameworks and Libraries に `NayutalSDK.xcframework` を追加し、Do Not Embed に設定します。SDK のコードはフレームワークのバイナリにリンクされます。Embed & Sign は動的形式専用です。このデモでは、`DemoScanKit` ターゲットが xcframework を `embed: false` で指定しています。
- `NayutalSDK.xcframework` をアプリのターゲットにも、同じアプリに含まれる他のターゲットにも追加しないでください。アプリはお客様のフレームワークを埋め込み（Embed & Sign）、私たちのものは何も埋め込みません。このデモでは、`SDKDemo` ターゲットは `DemoScanKit` だけに依存しています。
- フレームワークの単体テストのターゲットは、SDK ではなくお客様のフレームワークをリンクします。そのファイルは `NayutalSDK` を import できます。Xcode はビルド成果物の中からモジュールを見つけ、テストはフレームワークの中の SDK のコードを使います。テストのターゲットにも XCFramework を追加すると、テストのプロセスに 2 つ目のコピーが入ります。このデモでは、`SDKDemoTests` が `DemoScanKit` をリンクし、`NayutalSDK` を import しています。
- SDK が必要とするシステムフレームワークは Xcode がリンクします。お客様が追加するものはありません。
- フレームワークの中で SDK を import するすべてのファイルで、どちらの言語モードでも `internal import NayutalSDK` を使い、公開する宣言には SDK の型を使わないでください。同じフレームワークの別のファイルに通常の `import NayutalSDK` があると、ビルドが失敗します（"ambiguous implicit access level"）。このデモでは `Sources/` の 2 つのファイルがそうしており、アプリから見えるのは `DemoScan` と文字列だけです。
- 静的にリンクすると SDK のコードはお客様のフレームワークのバイナリの一部になるため、フレームワーク自身の `PrivacyInfo.xcprivacy` に SDK の項目を含める必要があります。項目はファイルの最上位の辞書の中に入れます。ファイルはフレームワークのターゲットに属し（Xcode の App Privacy ファイルテンプレートで作成します）、フレームワークのバンドルの直下に置かれます。このデモでは `Sources/PrivacyInfo.xcprivacy` で、INTEGRATION.md から写しています。

SDK をアプリ自身に埋め込む場合は動的形式 `NayutalSDK-1.19.0.xcframework.zip` を使い、アプリのターゲットで Embed & Sign にします。INTEGRATION.md の iOS のセクションで説明しています。

## 4. API キーを渡す

認証情報は gitignore 済みの `Secrets.xcconfig` に置きます。サンプルをコピーして値を入れてください。

```bash
cp Secrets.xcconfig.example Secrets.xcconfig
```

次に、この内容を編集します。

```xcconfig
NAYUTAL_BASE_URL = https:/$()/<base-url-you-received>/
NAYUTAL_API_KEY = your-key-here
```

本番環境のホスト `https://api.nayutalguard.com/` か、Nayutal からお渡しするテスト用のホストを使ってください。SDK 1.19.0 はこれ以外のホストを受け付けません。

URL の中の `$()` は誤植ではありません。Xcode が `//` をコメントの始まりとして読んでしまうのを防いでいます。値はビルド時に `Info.plist` に流し込まれ、起動時に読み取られるため、キーがソースコードに現れることはありません。

## 5. 生成、ビルド、実行

```bash
xcodegen generate
open SDKDemo.xcodeproj
```

シミュレーターを選んで Run を押してください。コマンドラインからは次のとおりです。

```bash
xcodegen generate
xcodebuild -project SDKDemo.xcodeproj -scheme SDKDemo \
  -destination 'generic/platform=iOS Simulator' build
```

特定のシミュレーター向けにビルドする場合は、機種を決め打ちせず、実際にある端末名を指定してください（`xcrun simctl list devices available`）。

```bash
xcodebuild -project SDKDemo.xcodeproj -scheme SDKDemo \
  -destination 'platform=iOS Simulator,name=iPhone 17' build
```

**Run Scan** をタップしてください。結果ブロックの先頭には SDK が返したスキーマ（このリリースでは `schema 1.11.0`）が表示され、その後に検出機構ごとのセクションが続きます。iOS では証明書ストアの確認（D7）が `SKIPPED` と表示されます。プラットフォームが証明書ストアの列挙手段を提供していないためで、SDK は推測せずにその旨を報告します。

デモは現行 API のホスト側の使い方も示します。キーがない場合は `NayutalConfigurationError` として通知されてスキャンは実行されません。`feeds` は各フィードの状態を報告します。測定できなかった検出は状態と理由を表示します（サインインページの背後で保留された D2 は `captive_portal` を報告します）。`weak_key:<host>` のような `observations` は、深刻度を変えずにそのまま表示します。ホストの `SDKActiveVpnProbe` は `vpnReading()` を実装し、読み取りに失敗した場合は `.noVpn` ではなく `.unknown` を返します。

SDK 1.19.0 で新しく加わった次の点は、`Sources/DemoScan.swift` にあります。

- DNS チェック（D2）が調べるサイトは公開サイトのため、プライベートアドレスの応答は正しくありません。同じスキャンで暗号化 DNS または Nayutal のサーバーの応答があった場合、そのようなサイトは、それぞれ `private_redirect:<domain>` の脅威になります。スコアが 80 以上の場合は Critical の脅威が 1 つになり、そのコードにこれらのサイトのドメイン名が含まれます。ネットワークが外部につながっていることを示すのがサイトの証明書だけで、スコアが 80 未満の場合、D2 は代わりに、理由 `private answer not proved` の `UNAVAILABLE` になります。デモはこれを「確認できなかった」と表示し、脅威とも合格とも扱いません。チェックが見たものは observations として表示します（`findingText`）。

SDK 1.18.0 と 1.19.0 で Android のために加わった項目（`tunnels`、`exitOperator`、`networkHeld`、`coverage`）は、iOS では常に `nil` です。マルウェアのチェックとスミッシングのチェックは iOS にはありません。どちらかを呼び出すと、理由 `not_supported_on_ios` の `SKIPPED` が返ります。

SDK 1.17.0 で加わった次の 3 点は、すべて `Sources/DemoScan.swift` にあります。

- ネットワークの外部からの応答がなかったスキャンでは、DNS チェック（D2）は `UNAVAILABLE`、理由 `no_outside_answer` となります。デモはこれを「確認できなかった」と表示し、脅威とも合格とも扱いません。チェックが見たものは observations として表示します。この検出は、スキャン開始から最長 20 秒後に届くことがあります。
- 証明書の脅威（D3）は、拒否した証明書がサイトの名前を含むかどうかを `certificateNamesSite` で示します。デモは 3 つの値をすべて表示します。`nil` は証明書の名前を読めなかったことを意味します。サイトの名前を含む証明書として扱い、`false` とはみなさないでください。
- デモは `refreshEnvironment` を渡します。そのため、スキャン中にネットワークが変わると、新しいネットワークでもう一度だけ測定します。クロージャはすべての値を読み直し、SDK が認める 2 秒以内に応答します。このときスキャンは 2 つ目のネットワークの行を表示し、結果のネットワークもそちらになります。この指定がない場合、変化によって取り消された検出は `network_changed` となります。

`Sources/DemoSdkConfig.swift` の SDK 設定には、1.8.0 で追加された 3 つの任意項目も明示しています。SDK の組み込みの値を指定した `dnsBaseline`、有効のままの `certificateCheck`、そしてベース URL への SDK の呼び出しに固定のテスト用ヘッダー `X-Demo-Client` を 1 つ追加する `requestHeaders` プロバイダーです。ネットワークのセクションには、各スキャンが使った DNS の基準が表示されます。基準を指定すると、項目を指定しない場合と 1 点だけ動作が異なります。指定したサーバーが端末自身の DNS サーバーである場合、そのスキャンではそのサーバーに問い合わせません。

デモが証明書チェックを無効にすることはありません。単体テスト（`SDKDemoTests` ターゲット）がそれを確認し、`certificateCheck` に `true` 以外を渡すデモのソースは CI が拒否します（`scripts/check-certificate-check.mjs`）。

```bash
xcodebuild -project SDKDemo.xcodeproj -scheme SDKDemo \
  -destination 'platform=iOS Simulator,name=iPhone 17' test
```

## 署名

`project.yml` では `DEVELOPMENT_TEAM` を空にしています。**シミュレーター**向けのビルドにはチームも署名用の証明書も不要なので、上記の手順はどの Mac でもそのまま動きます。**実機**で実行するには、`project.yml` の `DEVELOPMENT_TEAM` にお客様の Apple チーム ID を設定し、`xcodegen generate` をもう一度実行してください。Xcode がそのチームの開発用証明書でアプリに署名します。
