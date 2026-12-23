<!-- en-source: android/demo/README.md sha256:b967e3e7954f48488507776aff9a03dbc792dbc0f950a53b50b4f52ed9ee875a -->
# NayutalGuard SDK — Android デモ

English: [README.md](README.md)

> この日本語版は英語版（README.md）から翻訳したものです。英語版が正本です。コード、パス、バージョン、ハッシュ値、リンク先が英語版と同一であることを CI が検証しています。

SDK を組み込む一連の流れを示す最小限のホストアプリです。端末の情報を集め、SDK に渡し、検出結果を表示します。標準ウィジェットのみ、アクティビティは 1 つ、UI フレームワークは使いません。主役は組み込みであってアプリではありません。

このプロジェクトは**単独で**ビルドできます。お客様と同じ方法で、出荷済みの SDK 成果物を組み込んでいます。ここでビルドできるものは、お客様の環境でもビルドできます。

## 前提条件

- JDK 17
- API 35 を含む Android SDK（`compileSdk = 35`、`minSdk = 26`）
- `ANDROID_HOME` に SDK の場所を設定するか、このフォルダーを Android Studio で開いてください（自動で設定されます）

Gradle 本体は同梱しています。付属の `./gradlew` を使ってください。別途インストールは不要です。

## 1. SDK の成果物を入手する

`nayutal-sdk-1.19.0.aar` の入手先は次の 2 つのいずれかで、内容は同じバイト列です。

- 組み込みの際に Nayutal からお渡しした SDK パッケージ（通常はこちらです）
- **sdk-v1.19.0** の GitHub リリースのアセット。お客様の組み込みに `nayutalguard` リポジトリへのアクセスが含まれている場合に利用できます（このページは公開されていません）。

```text
https://github.com/nayutalinc/nayutalguard/releases/tag/sdk-v1.19.0
```

いずれの場合も、組み込む前に手順 2 で公開されているハッシュ値の一覧表と照合してください。

## 2. 使う前に検証する

リリースノートには成果物ごとに SHA-256 を掲載しています。ダウンロードしたファイルをそのページの値と照合してください。

```bash
shasum -a 256 nayutal-sdk-1.19.0.aar
```

`nayutal-sdk-1.19.0.aar` の期待値:

```text
30d08f07b05c2046d73e361a7722f3d78f44ffe2e6686467099eb62175769928
```

一致しない場合は作業を止めて、私たちにご連絡ください。その成果物に対してビルドしないでください。

## 3. 配置する

```bash
mkdir -p libs
cp /path/to/nayutal-sdk-1.19.0.aar libs/
```

`libs/*.aar` は意図的に gitignore しています。成果物はダウンロードして検証するものであり、コミットするものではありません。

## 4. API キーを渡す

キーはビルド時に注入し、ソースコードには決して書きません。

```bash
./gradlew assembleDebug -PNAYUTAL_API_KEY=your-key-here
```

繰り返しビルドする場合は、`~/.gradle/gradle.properties` に書いてください（このプロジェクトの外にあるため、誤ってコミットすることがありません）。

```properties
NAYUTAL_API_KEY=your-key-here
```

接続先は既定で本番環境の `https://api.nayutalguard.com/` です。Nayutal からお渡しするテスト用のホストを使う場合は、同じ方法で上書きしてください。SDK 1.19.0 はこれ以外のホストを受け付けません。

```bash
-PNAYUTAL_BASE_URL=https://<base-url-you-received>/
```

## 5. ビルドして実行する

```bash
./gradlew assembleDebug -PNAYUTAL_API_KEY=your-key-here
./gradlew installDebug  -PNAYUTAL_API_KEY=your-key-here   # device/emulator attached
```

その後、ランチャーから **Nayutal SDK Demo** を起動するか、次を実行してください。

```bash
adb shell am start -n com.nayutal.sdkdemo/.MainActivity
```

**Run Scan** をタップしてください。結果ブロックの先頭には SDK が返したスキーマ（このリリースでは `schema 1.11.0`）が表示され、その後に検出機構ごとのセクションが続きます。

デモは現行 API のホスト側の使い方も示します。キーがない場合は `NayutalConfigurationException` として通知されてスキャンは実行されません。`feeds` は各フィードの状態を報告します。測定できなかった検出は状態と理由を表示します（サインインページの背後で保留された D2 は `captive_portal` を報告します）。`weak_key:<host>` のような `observations` は、深刻度を変えずにそのまま表示します。

SDK 1.19.0 で新しく加わったのは次の 2 点です。

- DNS チェック（D2）が調べるサイトは公開サイトのため、プライベートアドレスの応答は正しくありません。同じスキャンで暗号化 DNS または Nayutal のサーバーの応答があった場合、そのようなサイトは、それぞれ `private_redirect:<domain>` の脅威になります。スコアが 80 以上の場合は Critical の脅威が 1 つになり、そのコードにこれらのサイトのドメイン名が含まれます。ネットワークが外部につながっていることを示すのがサイトの証明書だけで、スコアが 80 未満の場合、D2 は代わりに、理由 `private answer not proved` の `UNAVAILABLE` になります。デモはこれを「確認できなかった」と表示し、脅威とも合格とも扱いません。チェックが見たものは observations として表示します（`FindingText.kt`）。
- SDK に、端末そのものを調べる 2 つのチェックが加わりました。既知のマルウェアのチェック（`D5`）と、SMS に含まれる既知の不正なリンクのチェック（`D6`）です。どちらも、アプリが求めるまで動きません。このデモはどちらも求めず、`READ_SMS` も宣言していません。マニフェストの `QUERY_ALL_PACKAGES` は VPN アプリのチェックのためのもので、これを宣言していても、マルウェアのチェックは始まりません。使い方の例はガイドにあります: **https://docs.nayutalguard.com/ja/malware-and-smishing/**

SDK 1.18.0 で加わったのは次の 2 点です。

- VPN がオンで、このアプリが VPN の内側にない場合、または内側かどうかを読み取れない場合、乗っ取りを検出しなかった DNS チェック（D2）は `UNAVAILABLE`、理由 `host outside the VPN` となります。デモはこれを「確認できなかった」と表示し、脅威とも合格とも扱いません（`FindingText.kt`）。
- `DemoSdkConfig.kt` では、初期状態でオフの `describeOwnVpn` を有効にしています。これにより、VPN チェック（D1）はオンになっている VPN を一覧で示し（`tunnels`）、出口のチェック（D4）は出口のネットワーク事業者を示し（`exitOperator`）、ネットワークのセクションには `networkHeld` が表示されます。`networkHeld` が `true` でない場合は、VPN の行をもとに判断しないでください。VPN のアドレス、DNS サーバー、プロキシは画面に表示しません。

SDK 1.17.0 で加わった次の 2 点は、どちらも `FindingText.kt` にあります。

- ネットワークの外部からの応答がなかったスキャンでは、DNS チェック（D2）は `UNAVAILABLE`、理由 `no_outside_answer` となります。デモはこれを「確認できなかった」と表示し、脅威とも合格とも扱いません。チェックが見たものは observations として表示します。この検出は、スキャン開始から最長 20 秒後に届くことがあります。
- 証明書の脅威（D3）は、拒否した証明書がサイトの名前を含むかどうかを `certificateNamesSite` で示します。デモは 3 つの値をすべて表示します。`null` は証明書の名前を読めなかったことを意味します。サイトの名前を含む証明書として扱い、`false` とはみなさないでください。

`DemoSdkConfig.kt` の SDK 設定には、1.8.0 で追加された 3 つの任意項目も明示しています。SDK の組み込みの値を指定した `dnsBaseline`、有効のままの `certificateCheck`、そしてベース URL とフィード URL への SDK の呼び出しに固定のテスト用ヘッダー `X-Demo-Client` を 1 つ追加する `requestHeaders` プロバイダーです。ネットワークのセクションには、各スキャンが使った DNS の基準が表示されます。基準を指定すると、項目を指定しない場合と 1 点だけ動作が異なります。指定したサーバーが端末自身の DNS サーバーである場合、そのスキャンではそのサーバーに問い合わせません。

デモが証明書チェックを無効にすることはありません。単体テストがそれを確認し、`certificateCheck` に `true` 以外を渡すデモのソースは CI が拒否します（`scripts/check-certificate-check.mjs`）。

```bash
./gradlew testDebugUnitTest
```

## SDK を更新する

単体の `.aar` には依存関係の情報が含まれないため、このプロジェクトでは SDK の依存関係を自前で宣言しています（`dependencies` ブロックを参照）。新しい成果物に移行する際は、その一覧を SDK のリリースノートと照合し直してください。

依存関係の欠落は一様には現れません。ビルドが通ったことを信頼する前に、次の違いを知っておいてください。

- **実行時**の依存関係（okhttp、coroutines）が危険です。1 つ欠けていてもアプリはきれいにコンパイルされ、最初のスキャンで `NoClassDefFoundError` により落ちます。
- **コンパイル時**の依存関係（`androidx.annotation`）はビルド時にすぐ、目に見える形で失敗します。そのアノテーションは CLASS 保持のため VM が読み込むことはなく、実行時の失敗の原因にはなりません。

つまり、ビルドが成功しても一覧が完全であるとは言えません。SDK を更新したら、必ずアプリを起動してスキャンを実行してください。
