# 更新しても残るべきもの

公開中の版を使っている人が、新しい版に更新したときに、どうなるべきかをまとめた表です。新規インストールからの動きは、[acceptance/CHECKLIST.md](../acceptance/CHECKLIST.md)にあります。保存する設定や権限を増やすときは、この表と試験も同じPRで直します。

- **自動**: GitHub Actionsの「Update tests」で毎回確かめます。結果と画面は[最新の結果](https://github.com/75py/foldlytics-android/tree/acceptance-results-update)で見られます。
- 公開中の版も新しい版も、ソースからビルドして**試験用の鍵で署名したもの**です。Google Playが配るファイルと、本物の鍵での更新は、ここでは確かめていません。

| 番号 | 操作 | こうなるべき | 確認 | 試験と画面 |
| --- | --- | --- | --- | --- |
| 1 | 外側と内側の画面を使った記録がある状態で更新し、アプリを開く | 記録が始まった日時、外側と内側を使った時間、開いた回数が残っている(使用状況へのアクセスを取り消してから見るので、Androidから読み直したものではない) | 自動 | `recordsStay` 01 02 03 |
| 2 | ウィジェットを置き、期間を「Today」にしてから更新する | 同じ期間のまま残り、更新ボタンとタップも使える | 自動 | `widgetItsPeriodAndThePermissionStay` 01 02 03 |
| 3 | 使用状況へのアクセスを許可してから更新する | 許可したまま | 自動 | `widgetItsPeriodAndThePermissionStay` 02 |
| 4 | 「Adjust fold detection」で外側と内側の画面を記録してから更新する | 記録した値のまま | 自動 | `savedDisplaysStay` 01 02 |
| 5 | 何年分もの記録がある端末で更新する | 1と同じ | 実機 | なし |
| 6 | 製品版を、Google Playから更新する | 1から4と同じ | 実機 | なし |
