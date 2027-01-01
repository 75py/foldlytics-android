# Google Play Store Listing

Google Playに掲載する文章を書くときの決まりと、画像用の短いコピーです。

掲載する文章そのものは [`metadata/ja-JP/`](../../metadata/ja-JP) と [`metadata/en-US/`](../../metadata/en-US) にあります
（`title.txt`、`short_description.txt`、`full_description.txt`）。直すときはそちらを編集します。

文字数上限は2026-09-05に確認したPlay Console公式ヘルプに基づきます。

- アプリ名 / App name: 30文字
- 簡単な説明 / Short description: 80文字
- 詳しい説明 / Full description: 4,000文字
- 公式情報: <https://support.google.com/googleplay/android-developer/answer/9859152>

ストア上の名称には説明語を加えますが、端末上のアプリ名は`Foldlytics`のままにします。

- Google Play URL:
  <https://play.google.com/store/apps/details?id=com.nagopy.android.foldlytics>
- Privacy policy URL:
  <https://www.nagopy.com/privacy-policy/>

## 公開前の前提

- 日本語UIで公開する場合は日本語をデフォルトのストア言語とする。
- 日英のUIとストア画像を用意済み。提出時は各言語の画像が公開するバージョンの
  画面と一致していることを確認する。
- サポートURL、連絡先、Data safetyの回答は、提出時点の実装を再確認して入力する。

## 日本語（ja-JP）

### ストア画像用の短いコピー

フィーチャーグラフィック候補:

```text
折りたたみスマホ、どのくらい開いて使っていますか？
```

スクリーンショット見出し（機能名をそのまま書く。サブ行は付けない）:

1. `外側と内側の利用時間`
2. `アプリごとの利用時間`
3. `開いてから閉じるまでの時間`
4. `開いた回数の推移`
5. `ホーム画面のウィジェット`
6. `結果を画像で共有`

## English (en-US)

### Short copy for store graphics

Feature graphic candidate:

```text
How much do you use the inner display?
```

Screenshot headlines (plain names of the features, no subtitle):

1. `Cover and inner display time`
2. `Usage time by app`
3. `Time from open to close`
4. `Number of opens over time`
5. `Home screen widgets`
6. `Share results as an image`

## 表現上の統一ルール

- 機能名の列挙よりも、利用者が何を知り、振り返れるかを先に伝える。
- 0秒の扱いや内訳の件数など、細かな集計ルールは[集計方法と制約](../../docs/MEASUREMENT-ja.md)
  に任せ、ストア本文には利用判断に必要な制約を残す。
- バージョン間の変更説明ではなく、初めて読む人に現在のアプリを説明する。
- 日本語は`外側` / `内側`、英語は`cover display` / `inner display`を使う。
- `開いた回数`だけで終わらせず、本文では`検出した` / `detected`を付ける。
- `送信しない`ではなく`自動送信しない`とし、ユーザー操作によるCSV保存・共有を
  別に説明する。
- `利用時間`は端末全体、アプリ別は厳密には`表示時間`であることを、READMEと
  プライバシーポリシーで補足する。
- 対応端末を保証できないため、ストア本文では個別メーカー名を列挙せず
  `対応する折りたたみAndroid端末` / `compatible foldable Android device`とする。
