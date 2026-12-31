# GeminiApp の設計

アプリの構造と、操作したときにコードがどの順で動くかを説明します。初めて読むときは、1章と2章を読んでから、知りたいタブの章に進んでください。

モジュールの一覧と依存のルールは [README](../README.md#モジュール構成) にあります。

## 1. 全体像

### 3つのタブの違い

| | On-Device AI | Cloud AI | AppFunctions |
| --- | --- | --- | --- |
| できること | 文章から回答を生成する | 画像と文章から回答を生成する | アプリの機能を Android に公開する |
| 処理する場所 | 端末内（Gemini Nano） | クラウド（Gemini Flash） | 端末内（アプリのサービス） |
| 使うライブラリ | ML Kit GenAI | Firebase AI | AndroidX AppFunctions |
| 処理の始まり | 画面のボタン | 画面のボタン | 画面の外（adb や AI エージェント） |
| ViewModel と Repository | 使う | 使う | 使わない |
| 説明 | [3章](#3-on-device-ai-タブ) | [4章](#4-cloud-ai-タブ) | [5章](#5-appfunctions-タブ) |

### 層の役割

AI を使う2つのタブは、同じ4つの層でできています。矢印は呼び出しの向きです。

```mermaid
graph LR
    Screen["Screen<br/>表示と操作の受け取り"] --> ViewModel["ViewModel<br/>状態の管理"]
    ViewModel --> Repository["Repository<br/>AI の呼び出しとエラーの変換"]
    Repository --> SDK["AI SDK<br/>回答の生成"]
```

| 層 | 知っていること | 知らないこと | 置き場所 |
| --- | --- | --- | --- |
| Screen | UiState の表示方法 | 回答の作り方 | `:feature:*` |
| ViewModel | 入力、処理中、結果などの状態 | どの SDK を使うか | `:feature:*` |
| Repository | SDK の使い方とエラーの意味 | 画面の状態や文言 | `:core:data` |

`:app` は、これらの部品を生成してつなぎ、画面を切り替えます。

## 2. 共通の仕組み

### 起動から画面表示まで

```mermaid
sequenceDiagram
    participant Android
    participant App as GeminiApplication
    participant Activity as MainActivity
    participant Factory as AppViewModelProvider
    participant Container as AppContainer
    participant Screen as OnDeviceAiScreen

    Android->>App: onCreate()
    App->>App: installAppCheckProvider()
    Android->>Activity: onCreate()
    Activity->>Activity: 選択中のタブを決める（初期値は On-Device AI）
    Activity->>Factory: viewModel(factory)
    Factory->>Container: Repository を取得
    Container-->>Factory: 初回だけ生成して返す
    Factory-->>Activity: OnDeviceAiViewModel
    Activity->>Screen: ViewModel を引数で渡して表示
```

| ファイル | 役割 |
| --- | --- |
| [`GeminiApplication`](../app/src/main/java/com/example/geminiapp/GeminiApplication.kt) | アプリの入口。App Check を設定し、`AppContainer` を持つ |
| [`MainActivity`](../app/src/main/java/com/example/geminiapp/MainActivity.kt) | 下部のタブと、各タブに対応する画面を組み立てる |
| [`AppContainer`](../app/src/main/java/com/example/geminiapp/di/AppContainer.kt) | Repository を生成し、アプリ全体で共有する |
| [`AppViewModelProvider`](../app/src/main/java/com/example/geminiapp/di/AppViewModelProvider.kt) | ViewModel に必要な部品を渡して生成する |

Repository も、その中の AI のモデルも `by lazy` で、必要になるまで生成されません。Cloud AI のタブを開かなければ、Cloud AI の Repository は作られません。

ViewModel は `MainActivity` に属します。そのため、処理中に別のタブへ移動しても処理は続き、戻ると結果を確認できます。

### タブの切り替え

[`TopLevelRoute`](../app/src/main/java/com/example/geminiapp/navigation/TopLevelRoute.kt) がタブの名前とアイコンを定義し、[`NavigationState`](../app/src/main/java/com/example/geminiapp/navigation/NavigationState.kt) が選択中のタブとタブごとの履歴を持ちます。`MainActivity` の `entryProvider` が、ルートと画面を対応付けます。

「戻る」の動作は次のとおりです。

1. タブ内に履歴があれば、1つ前の画面に戻る（今は各タブ1画面なので、起こらない）
2. 履歴がなければ、開始タブの On-Device AI に戻る
3. 開始タブで戻ると、アプリを離れる

### 画面の状態

AI を使う2つのタブは、画面の状態を1つの UiState にまとめ、ViewModel が持ちます。UiState が変わると、Compose が画面を描き直します。Screen は操作を ViewModel に伝えるだけで、状態を直接変えません。

結果の部分は、次の4つの状態のどれかになります。

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Loading: 送信
    Loading --> Success: 回答を取得
    Loading --> Error: AiException
    Success --> Loading: 再送信
    Error --> Loading: 再送信
```

`canSend` は、指示文が空のときと `Loading` の間は `false` になり、ボタンを押せなくします。`Loading` の間も入力は編集でき、結果が届いても編集内容は消えません。

### 状態の復元

| 状態 | 画面回転 | システムによるプロセス終了 |
| --- | --- | --- |
| 選択中のタブ | 残る | 復元する |
| 指示文、選択した画像 | 残る | 復元する |
| 成功した回答 | 残る | 復元する |
| 処理中、エラー | 残る | 復元しない（`Idle` に戻る） |

画面回転では ViewModel が残るので、処理もそのまま続きます。プロセスが終了すると ViewModel も消えるため、復元する値は `SavedStateHandle` にも保存しています。タブの状態は、Navigation 3 と Compose の保存機能を使います。

新しく送信するときは、保存済みの回答を先に消します。古い回答が、新しい指示文の結果として復元されるのを防ぐためです。

### エラーの扱い

エラーは2段階で変換します。

```mermaid
graph LR
    A["SDK の例外"] -->|Repository| B["AiException"]
    B -->|ViewModel| C["文言のリソース ID"]
    C -->|Screen| D["画面の表示"]
```

| [`AiException`](../core/data/src/main/java/com/example/geminiapp/data/AiException.kt) | 意味 | 利用者への案内 |
| --- | --- | --- |
| `Unavailable` | 端末や設定の条件により使えない | タブごとに異なる |
| `RateLimited` | 混雑、または利用上限 | 時間をおいて試す |
| `Network` | 通信エラー、または時間切れ | 接続を確認する |
| `Blocked` | 入力または応答がブロックされた | 指示文を変える |
| `EmptyResponse` | 応答に文章がない | もう一度試す |
| `Unknown` | 上記以外 | もう一度試す |

共通の文言は [`:core:ui`](../core/ui/src/main/res/values/strings.xml) に、`Unavailable` の文言は各機能モジュールにあります。SDK の元の例外は画面に出さず、Repository がログに出力します。

`CancellationException` は変換せず、そのまま投げ直します。これはエラーではなく、コルーチンの中止を伝える合図だからです。
