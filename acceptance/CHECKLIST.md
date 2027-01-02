# Foldlyticsの動作一覧

このアプリがどう動くべきかをまとめた表です。画面や機能を変えるときは、この表と試験も同じPRで直します。

- **自動**: GitHub Actionsの受け入れ試験で毎回確かめます。結果と画面は[最新の結果](https://github.com/75py/foldlytics-android/tree/acceptance-results)で見られます。
- **実機**: エミュレーターでは確かめられないため、人が実機で確かめます。

「試験と画面」の数字は、その試験で撮った画面の番号です。

## 最初の準備

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 1 | 「Review details」をタップする | 設定を開く前に、データの扱いが説明される | 自動 | `explainsDataUseBeforeOpeningUsageAccessSettings` 01 |
| 2 | 説明に同意する | 使用状況へのアクセスの設定画面が開く | 自動 | `explainsDataUseBeforeOpeningUsageAccessSettings` 02 |
| 3 | あとから許可を取り消す | 保存済みの記録は見られ、新しく記録するには許可が必要だと表示される | 自動 | `recordsStayWhenUsageAccessIsTakenAway` 01 |

## ホーム画面

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 4 | 閉じたまま端末を使う | 外側の画面を使った時間として記録される | 自動 | `showsUsageOnTheCoverAndInnerScreens` 01 |
| 5 | 端末を開く | 内側の画面を使用中と表示される | 自動 | `showsUsageOnTheCoverAndInnerScreens` 02 |
| 6 | 対象期間を「7 days」に変える | 7日分の集計に変わる | 自動 | `periodAndTrendsCanBeChanged` 01 |
| 7 | 対象期間を「Custom」にして日付を選ぶ | 選んだ期間の集計に変わる | 自動 | `periodAndTrendsCanBeChanged` 04 05 |
| 8 | 推移のグラフを切り替える | 内側の画面の割合と、開いた回数の推移が見られる | 自動 | `periodAndTrendsCanBeChanged` 02 03 |
| 9 | 集計を画像で共有する | 共有する画像を確認してから、共有先を選べる | 自動 | `summaryCanBeShared` 01 02 |

## くわしい記録

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 10 | 端末を開いてアプリを使い、閉じる | 開いた回数が1回増え、使ったアプリの名前が表示される | 自動 | `openingIsCountedWithTheAppsUsed` 01 02 |
| 11 | 「Most-used apps」を開く | 外側と内側で使ったアプリが、時間の長い順に並ぶ | 自動 | `appsAreListedByTheDisplayTheyWereUsedOn` 01 |
| 12 | どちらの画面で長く使ったかで絞り込む | その画面で長く使ったアプリだけが表示される | 自動 | `appsAreListedByTheDisplayTheyWereUsedOn` 02 03 |

## ウィジェット

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 13 | ホーム画面に置く | 内側の画面を使った割合が、アプリと同じ値で表示される | 自動 | `widgetShowsUsageAndOpensTheApp` 02 |
| 14 | ウィジェットをタップする | アプリが開き、ウィジェットと同じ期間が表示される | 自動 | `widgetShowsUsageAndOpensTheApp` 03 |
| 15 | 許可を与える前にウィジェットを置く | 許可が必要だと表示される | 自動 | `widgetCanBeRefreshedAndChanged` 02 |
| 16 | 更新ボタンをタップする | 最新の値に変わる | 自動 | `widgetCanBeRefreshedAndChanged` 03 |
| 17 | 期間を「Today」に変える | 今日の集計に変わる | 自動 | `widgetCanBeRefreshedAndChanged` 04 05 |

## メニュー

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 18 | 「Adjust fold detection」で、外側と内側の画面を記録する | 記録した値で判定され、消すと自動の判定に戻る | 自動 | `foldDetectionCanBeAdjusted` 02 03 |
| 19 | 閉じたまま、内側の画面として記録しようとする | 外側と似すぎているため、記録できないと表示される | 自動 | `foldDetectionCanBeAdjusted` 01 |
| 20 | 「Posture diagnostics」と「Adjust fold detection」を開く | それぞれの画面が開く | 自動 | `menuScreensOpen` 01 02 |
| 21 | 「Save all-time CSV」をタップし、保存する | 日ごとの使用時間がCSVに保存される | 自動 | `csvIsSavedAndTheReportCanBeShared` 01 |
| 22 | 「Share diagnostic report」をタップする | 診断レポートを共有する画面が開く | 自動 | `csvIsSavedAndTheReportCanBeShared` 02 |
| 23 | 「Open source licenses」をタップする | ライセンスの一覧が開く | 自動 | `menuScreensOpen` 03 |
| 24 | 「Privacy policy」をタップする | プライバシーポリシーのページが開く | 自動 | `menuScreensOpen` 04 |

## 端末の状態が変わったとき

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 25 | 日本語の設定でアプリを開く | 日本語で表示される | 自動 | `japaneseIsShown` 01 02 03 04 |
| 26 | 使っている途中で、端末を開閉したり、画面の向きを変えたりする | 見ていた画面と、選んだ期間が変わらない | 自動 | `screenStaysWhenTheDeviceChanges` 01 02 03 04 |
| 27 | 使っている途中で、端末の言語を日本語に変える | 日本語の表示に変わり、見ていた画面と選んだ期間は変わらない | 自動 | `screenStaysWhenTheDeviceChanges` 05 |
| 28 | アプリを開かずに1日使う | 6時間ごとに自動で記録される | 実機 | なし |
| 29 | アプリを更新した直後に、記録が多い端末で開く | 記録を集計している間、集計中であることが表示され、「記録範囲はまだありません」とは表示されない。終わると、これまでの記録が表示される | 実機 | なし |
