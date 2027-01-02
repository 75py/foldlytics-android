# Foldlytics

[English](README.md)

折りたたみスマホを、実際どれくらい開いて使っていますか？

Foldlyticsは、対応する折りたたみAndroid端末で、外側・内側ディスプレイの利用時間、検出した「開いた」回数、画面別のアプリ利用状況を確認するためのアプリです。

ダウンロード：[https://play.google.com/store/apps/details?id=com.nagopy.android.foldlytics](https://play.google.com/store/apps/details?id=com.nagopy.android.foldlytics)

[Foldlyticsを作った理由と設計方針](docs/CONCEPT-ja.md)

[集計方法と制約](docs/MEASUREMENT-ja.md)

[プライバシーポリシー](https://www.nagopy.com/privacy-policy/)

## 分かること

- ホーム画面ウィジェットで、内側利用割合と利用サマリーを確認。
- 外側・内側ディスプレイごとの利用時間と、内側を使った割合。
- 検出した「開いた」回数。
- 1回の内側画面利用ごとの時間の中央値・平均値・最長時間、長く使った最大3回と
  アプリ別内訳。
- 記録のある1日あたりに開いた回数。
- 記録のある日数と、内側を使った日数。
- 長期間の内側利用割合と開いた回数の推移。
- 十分な履歴がある場合の、記録開始後30日と直近30日の比較。
- 表示時間の合計、外側、または内側を基準にしたアプリ別ランキング。
- アプリごとの外側・内側割合と、割合が高い画面ごとの実時間ランキング。
- データ充足率と収集状態。
- 保存している全期間を対象にした日次CSV。

内側画面の利用は、検出した「開いた」から、その後に検出した「閉じた」までを1回として扱い
ます。状態を確認できた0秒の利用も統計に含めます。正の長さの区間で、画面やロックの状態から
利用中とも非利用とも判断できない時間が1つでもある場合は、後で状態が分かってもその回全体を
統計から除外します。画面消灯またはロック中と確認できた時間は0秒として扱い、開閉が同じ時刻
なら正当な0秒として残します。長く使った最大3回には、アプリまたは同時利用したアプリの
組み合わせを最大3件表示します。同時利用は確実にresume中のアプリを組み合わせ、各区間の
時間を1回だけ数えます。上位3件以外、ランチャーから起動できないアプリを含む時間、アプリを
特定できない時間は「その他」にまとめます。確実にresume中のアプリが1つだけなら、過去のアクティビティイベントから別の
アプリがresume中かもしれない場合でも、そのアプリへセッション時間を配分します。このため、
Androidの根拠が曖昧な実際の分割利用は近似される場合があります。分析にはすでに端末内へ保存
している利用状況イベントを使い、新しい権限やデータ
の自動送信は追加しません。派生キャッシュは保存済みの元イベントから再生成できます。

アプリ別ランキングは、利用時間の合計が長い順で表示します。外側・内側それぞれの利用時間順にも
切り替えられます。「よく使う画面」では、アプリごとの外側と内側の利用時間を比べ、長く使った側の
一覧に表示します。各一覧は、その画面での利用時間が長い順です。外側と内側の利用時間が同じアプリは、
どちらの一覧にも表示しません。使用した画面が不明な時間は別に表示し、合計や割合には含めません。
ランチャーから起動できるアプリだけをアイコン付きで表示します。サービスやシステム内部コンポーネントは、メイン画面ではなく
診断レポートに残します。

## ホーム画面ウィジェット

ホームアプリのウィジェット一覧からFoldlyticsを追加します。2×2から内側利用割合を円グラフで
表示し、文字サイズを大きくしても円グラフを維持します。横に広げると共有画像のように、
円グラフの横に内側・外側の利用時間と「開いた回数」をまとめて表示します。
縦に広げても各項目の間隔は変わりません。
期間は1日・7日・30日から選べ、初期値は7日です。

表示は最後に同期できた記録に基づきます。対象日付と最終同期日時を確認してください。
更新ボタンから同期でき、ウィジェット本体をタップすると対応する期間の分析を開きます。
記録がない場合や利用状況へのアクセスが必要な場合は、その状態を表示します。

## ビルドとテスト

JDK 17とAndroid SDK 37を使用します。

```shell
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

一括で確認する場合は、次を実行します。

```shell
./gradlew testDebugUnitTest assembleDebug
```

デバッグAPKの出力先は`app/build/outputs/apk/debug/app-debug.apk`です。デバッグ版の
Application IDは`com.nagopy.android.foldlytics.debug`、公開版は
`com.nagopy.android.foldlytics`です。

`connectedDebugAndroidTest`は対象アプリを再インストールする場合があります。その際、
端末内データを消去する可能性があります。履歴を蓄積している端末では実行せず、
エミュレーターまたはテスト専用端末を使用してください。

## 更新の試験

`update/`は、新規インストールではわからないこと、つまり、公開中の版を使っている人がアプリを更新しても
何も失われないことを確かめます。公開中の版を入れて、人と同じ操作で設定し、その上に新しい版を入れて、
記録した利用状況、ウィジェットとその期間、使用状況へのアクセス、保存した画面の値を見ます。
[GitHub Actions](.github/workflows/update.yml)が、PRのたびと`main`で動かします。結果は
[acceptance-results-update](https://github.com/75py/foldlytics-android/tree/acceptance-results-update)
ブランチに、残るべきものの一覧は[CHECKLIST.md](update/CHECKLIST.md)にあります。

どちらの版もソースからビルドし、**同じ試験用の鍵**で署名します。Google Playが配るファイルと、
本物の鍵での更新は、ここでは試験していません。

新しい版を公開したら、ワークフローの`update-from`をそのタグに上げてください。新しく何かを保存する
ときは、同じPRで、この試験とCHECKLIST.mdにも足してください。

## 自動チェック

レビューで見落としやすい点を、[Guardrails](.github/workflows/guardrails.yml)がPRのたびに確かめます。
ライブラリの弱点はあとから見つかることもあるので、週に1回も動きます。

| 失敗するとき | 対応 |
| --- | --- |
| リリースビルドの権限や、画面・サービスが、[release-manifest.xml](app/release-manifest.xml)と違う | 意図した変更なら、`./gradlew :app:assembleRelease` でビルドしてから `scripts/check-release-manifest.sh --update` を実行する |
| [gradle.lockfile](app/gradle.lockfile)にないライブラリや版がアプリに入る | 意図した変更なら、`./gradlew :app:dependencies --configuration releaseRuntimeClasspath --write-locks` を実行する |
| アプリのライブラリに[既知の弱点](https://osv.dev)がある | ライブラリを更新する |
| Android lintがコードにセキュリティの問題を見つけた | コードを直す |
| Gradle本体か、それを起動するファイルが、Gradleの公開したものと違う | `./gradlew wrapper --gradle-version <version> --gradle-distribution-sha256-sum <checksum>` で更新する。値は[Gradleの一覧](https://gradle.org/release-checksums/)から取る |
| [zizmor](https://docs.zizmor.sh/audits/)がGitHub ActionsやDependabotに危ない設定を見つけた | 設定を直す |
| ブランチの名前が`claude/break-check-`で始まる | マージしない。試験が気づくかを見るために、わざとアプリを壊したブランチ |

更新したファイルは、それが必要になった変更と一緒にコミットし、PRに理由を書いてください。
Gradleのプラグインなど、アプリをビルドする道具は対象外です。

## 主な構成

- `app/src/main/java/com/nagopy/android/foldlytics/`：Activity、Application、ViewModel。
- `data/`：UsageStats読み取り、同期、Room保存、集計、CSV生成。
- `model/`：不変のドメイン値と期間選択ルール。
- `ui/`：Composeのホーム、グラフ、校正、診断画面。
- `app/src/test/`：再現性のあるJVMテスト。
- `app/src/androidTest/`：データベースとComposeの実機テスト。
- `docs/`：プロダクト文書。
- `metadata/`：Google Playに掲載する文章と画像、リリースノート。
- `store-assets/google-play/`：掲載する画像のソースと、文章の決まり。

## 使用技術

- Kotlin / Jetpack Compose
- Android Gradle Plugin 9.3.0
- `UsageStatsManager.queryEvents()`
- Jetpack WindowManager
- `TYPE_HINGE_ANGLE`による診断
- Room
- WorkManager

## 年齢シグナル（カリフォルニア州法）

カリフォルニア州の[Digital Age Assurance Act](https://california.public.law/codes/civil_code_section_1798.501)が、2027年1月1日からすべてのアプリ開発者に求めているため、起動時にGoogle Playへ利用者の年齢範囲を問い合わせます。年齢によって動作は変わりません。結果は破棄し、保存も送信もしません。共有が義務の地域でなければ問い合わせず、失敗しても無視します。

- **場所**：`AgeSignal.kt`、`MainActivity.kt`からの呼び出し1か所、依存関係`com.google.android.play:age-signals`。ほかの処理はこれらに依存していません。
- **見直し**：targetSdkを上げるとき。少なくとも年1回。[対象地域](https://developer.android.com/distribute/age-appropriate-experiences/regional-protections)と[ライブラリの更新履歴](https://developer.android.com/google/play/age-signals/release-notes)を確認します。最終確認：2026-12-29（ライブラリ0.0.6）。
- **削除**：法律の対象でなくなったら、`AgeSignal.kt`、呼び出し、依存関係、この節を消します。

## ライセンス

Foldlyticsは[Apache License 2.0](LICENSE)のもとで公開しています。
