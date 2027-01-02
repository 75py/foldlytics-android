# 更新の試験の結果(1.3.4から)

✅ 合格: 3件の試験のうち3件が成功しました。👤の2項目は自動では試せません。

公開中の1.3.4を入れて設定し、そこへ新しい版を上書きで入れて、残るべきものが残るかを試しました。どちらもソースからビルドし、**試験用の鍵で署名したもの**です。Google Playが配るファイルそのものではありません。

`claude/project-thread-jddq9v`, [run](https://github.com/75py/foldlytics-android/actions/runs/53293415727)

## 「こう動くべき」の一覧
| 番号 | 操作 | こうなるべき | 結果 | 画面 |
| --- | --- | --- | --- | --- |
| 1 | 外側と内側の画面を使った記録がある状態で更新し、アプリを開く | 記録が始まった日時、外側と内側を使った時間、開いた回数が残っている(使用状況へのアクセスを取り消してから見るので、Androidから読み直したものではない) | ✅ | <a href="recordsStay-01-before.png"><img src="recordsStay-01-before.png" width="130"></a> <a href="recordsStay-02-after.png"><img src="recordsStay-02-after.png" width="130"></a> <a href="recordsStay-03-openings-after.png"><img src="recordsStay-03-openings-after.png" width="130"></a> |
| 2 | ウィジェットを置き、期間を「Today」にしてから更新する | 同じ期間のまま残り、更新ボタンとタップも使える | ✅ | <a href="widgetItsPeriodAndThePermissionStay-01-before.png"><img src="widgetItsPeriodAndThePermissionStay-01-before.png" width="130"></a> <a href="widgetItsPeriodAndThePermissionStay-02-after.png"><img src="widgetItsPeriodAndThePermissionStay-02-after.png" width="130"></a> <a href="widgetItsPeriodAndThePermissionStay-03-tapped.png"><img src="widgetItsPeriodAndThePermissionStay-03-tapped.png" width="130"></a> |
| 3 | 使用状況へのアクセスを許可してから更新する | 許可したまま | ✅ | <a href="widgetItsPeriodAndThePermissionStay-02-after.png"><img src="widgetItsPeriodAndThePermissionStay-02-after.png" width="130"></a> |
| 4 | 「Adjust fold detection」で外側と内側の画面を記録してから更新する | 記録した値のまま | ✅ | <a href="savedDisplaysStay-01-before.png"><img src="savedDisplaysStay-01-before.png" width="130"></a> <a href="savedDisplaysStay-02-after.png"><img src="savedDisplaysStay-02-after.png" width="130"></a> |
| 5 | 何年分もの記録がある端末で更新する | 1と同じ | 👤 人が確認 |  |
| 6 | 製品版を、Google Playから更新する | 1から4と同じ | 👤 人が確認 |  |

## 試験ごとの画面

### ✅ widgetItsPeriodAndThePermissionStay

<img src="widgetItsPeriodAndThePermissionStay-01-before.png" width="260" title="widgetItsPeriodAndThePermissionStay-01-before">
<img src="widgetItsPeriodAndThePermissionStay-02-after.png" width="260" title="widgetItsPeriodAndThePermissionStay-02-after">
<img src="widgetItsPeriodAndThePermissionStay-03-tapped.png" width="260" title="widgetItsPeriodAndThePermissionStay-03-tapped">

### ✅ savedDisplaysStay

<img src="savedDisplaysStay-01-before.png" width="260" title="savedDisplaysStay-01-before">
<img src="savedDisplaysStay-02-after.png" width="260" title="savedDisplaysStay-02-after">

### ✅ recordsStay

<img src="recordsStay-01-before.png" width="260" title="recordsStay-01-before">
<img src="recordsStay-02-after.png" width="260" title="recordsStay-02-after">
<img src="recordsStay-03-openings-after.png" width="260" title="recordsStay-03-openings-after">
