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

## 3. On-Device AI タブ

### できること

入力した文章を端末内の Gemini Nano に渡し、回答を表示します。

### 関係するファイル

| ファイル | 役割 |
| --- | --- |
| [`OnDeviceAiScreen`](../feature/ondevice/src/main/java/com/example/geminiapp/feature/ondevice/OnDeviceAiScreen.kt) | 入力欄、Run ボタン、結果の表示 |
| [`OnDeviceAiUiState`](../feature/ondevice/src/main/java/com/example/geminiapp/feature/ondevice/OnDeviceAiUiState.kt) | 画面の状態 |
| [`OnDeviceAiViewModel`](../feature/ondevice/src/main/java/com/example/geminiapp/feature/ondevice/OnDeviceAiViewModel.kt) | 状態の更新と Repository の呼び出し |
| [`OnDeviceAiRepository`](../core/data/src/main/java/com/example/geminiapp/data/OnDeviceAiRepository.kt) | ViewModel から見た窓口（interface） |
| [`MlKitOnDeviceAiRepository`](../core/data/src/main/java/com/example/geminiapp/data/MlKitOnDeviceAiRepository.kt) | ML Kit GenAI を使う実装 |

### 処理の流れ

Run を押してから、回答が出るまでの流れです。

```mermaid
sequenceDiagram
    actor User as 利用者
    participant Screen as OnDeviceAiScreen
    participant VM as OnDeviceAiViewModel
    participant Repo as MlKitOnDeviceAiRepository
    participant SDK as ML Kit GenAI

    User->>Screen: Run を押す
    Screen->>VM: sendPrompt()
    VM->>VM: 前回の回答を消し、Loading にする
    VM->>Repo: generateText(prompt)
    Repo->>SDK: generateContent(prompt)
    alt 成功
        SDK-->>Repo: 回答の候補
        Repo-->>VM: 最初の候補の文章
        VM->>VM: 回答を保存し、Success にする
    else 失敗
        SDK-->>Repo: GenAiException
        Repo-->>VM: AiException
        VM->>VM: Error にする
    end
    VM-->>Screen: uiState の変更を反映
```

### 固有の注意点

- **エラーの判定**: `GenAiException` のエラーコードで分類します。端末の非対応、空き容量の不足、システムの更新が必要な場合は `Unavailable` です。
- **使わない分類**: 端末内で処理するため、`Network` に変換するコードはありません。
- **モデルが未取得の端末**: Gemini Nano のダウンロードを始める処理や、専用の案内はまだありません。

状態とエラーの共通の動きは、[画面の状態](#画面の状態)と[エラーの扱い](#エラーの扱い)を見てください。

## 4. Cloud AI タブ

### できること

3枚の見本画像から1枚を選び、文章と一緒にクラウドの Gemini Flash に送って、回答を表示します。

### 関係するファイル

| ファイル | 役割 |
| --- | --- |
| [`CloudAiScreen`](../feature/cloud/src/main/java/com/example/geminiapp/feature/cloud/CloudAiScreen.kt) | 画像の選択、入力欄、Go ボタン、結果の表示 |
| [`CloudAiUiState`](../feature/cloud/src/main/java/com/example/geminiapp/feature/cloud/CloudAiUiState.kt) | 画面の状態と、見本画像の一覧 |
| [`CloudAiViewModel`](../feature/cloud/src/main/java/com/example/geminiapp/feature/cloud/CloudAiViewModel.kt) | 状態の更新と Repository の呼び出し |
| [`CloudAiRepository`](../core/data/src/main/java/com/example/geminiapp/data/CloudAiRepository.kt) | ViewModel から見た窓口（interface） |
| [`FirebaseCloudAiRepository`](../core/data/src/main/java/com/example/geminiapp/data/FirebaseCloudAiRepository.kt) | Firebase AI を使う実装 |
| `AppCheckProvider`（[debug](../app/src/debug/java/com/example/geminiapp/di/AppCheckProvider.kt) / [release](../app/src/release/java/com/example/geminiapp/di/AppCheckProvider.kt)） | App Check の設定。ビルドの種類で中身が変わる |

### 処理の流れ

Go を押してから、回答が出るまでの流れです。

```mermaid
sequenceDiagram
    actor User as 利用者
    participant Screen as CloudAiScreen
    participant VM as CloudAiViewModel
    participant Repo as FirebaseCloudAiRepository
    participant SDK as Firebase AI
    participant Gemini as Gemini Flash

    User->>Screen: Go を押す
    Screen->>VM: sendPrompt()
    VM->>VM: 前回の回答を消し、Loading にする
    VM->>Repo: generateText(imageRes, prompt)
    Repo->>Repo: IO スレッドで画像を読み込む
    Repo->>SDK: generateContent(画像と文章)
    SDK->>Gemini: App Check のトークンを付けて送信
    alt 成功
        Gemini-->>SDK: 回答
        SDK-->>Repo: 応答
        Repo-->>VM: 回答の文章
        VM->>VM: 回答を保存し、Success にする
    else 失敗
        SDK-->>Repo: Firebase AI の例外
        Repo-->>VM: AiException
        VM->>VM: Error にする
    end
    VM-->>Screen: uiState の変更を反映
```

### On-Device AI との違い

| | On-Device AI | Cloud AI |
| --- | --- | --- |
| 入力 | 文章 | 画像と文章 |
| 指示文の初期値 | 空 | レシピを頼む文章 |
| 待ち時間の上限 | アプリでは設定していない | 60秒 |
| 事前の設定 | 対応端末が必要 | Firebase と App Check の設定が必要 |

### 固有の注意点

- **App Check**: 正規のアプリからの利用かを Firebase が確かめる仕組みです。デバッグ版では、ログに出るデバッグトークンを Firebase コンソールに登録します。トークンは秘密情報なので、コミットしないでください。
- **公開版では使えない**: 公開版の App Check は未設定で、設定するまで Cloud AI の要求は拒否されます。
- **ブロックの判定**: `ResponseStoppedException` は文字数の上限でも発生します。そのため、停止理由が安全性や無断引用などのときだけ `Blocked` にします。
- **時間切れの判定**: サーバー側の時間切れには専用の例外がないため、メッセージの内容で判定し、`Network` にします。

状態とエラーの共通の動きは、[画面の状態](#画面の状態)と[エラーの扱い](#エラーの扱い)を見てください。

## 5. AppFunctions タブ

### できること

名前を渡すとあいさつを返す `greet` を、Android に公開しています。タブの画面は説明を表示するだけで、`greet` を実行しません。実行するのは、adb や、Android に許可された AI エージェントです。

### 関係するファイル

| ファイル | 役割 |
| --- | --- |
| [`AppFunctionsScreen`](../feature/appfunctions/src/main/java/com/example/geminiapp/feature/appfunctions/AppFunctionsScreen.kt) | 説明の表示 |
| [`MyAppFunctionService`](../feature/appfunctions/src/main/java/com/example/geminiapp/feature/appfunctions/MyAppFunctionService.kt) | `greet` の処理と、AI エージェント向けの説明 |
| [`AndroidManifest.xml`](../feature/appfunctions/src/main/AndroidManifest.xml) | サービスを Android に登録する |
| [`app_metadata.xml`](../feature/appfunctions/src/main/res/xml/app_metadata.xml) | アプリ全体で何ができるかの説明 |

### 処理の流れ

ビルド時に、KSP が `MyAppFunctionService` から次の2つを生成します。どちらもリポジトリには含まれません。

- `MyGeneratedAppFunctionService`: 要求を受け取り、対応する関数を呼ぶサービス
- `my_app_functions.xml`: 関数の名前、引数、説明を Android に伝える定義

実行時の流れは次のとおりです。

```mermaid
sequenceDiagram
    participant Caller as adb / AI エージェント
    participant Android
    participant Generated as MyGeneratedAppFunctionService
    participant Service as MyAppFunctionService

    Note over Android: インストール後、定義をもとに greet を登録
    Caller->>Android: 使える関数を調べる
    Android-->>Caller: greet の定義と説明
    Caller->>Android: greet を name = "Taro" で実行
    Android->>Generated: onExecuteFunction(request)
    Generated->>Service: greet("Taro")
    Service-->>Generated: "Hello, Taro! ..."
    Generated-->>Android: 応答
    Android-->>Caller: 結果
```

### 固有の注意点

- **画面を通らない**: `MainActivity`、ViewModel、Repository は使いません。アプリを開いていなくても実行できます。
- **KDoc も動作の一部**: `greet` の KDoc は、`isDescribedByKDoc = true` により定義に含まれます。AI エージェントが関数を選ぶ手がかりになるため、普通のコメントのつもりで変えないでください。
- **名前をそろえる**: サービス名と定義ファイル名は、`@AppFunctionServiceEntryPoint` と Manifest の両方に書かれています。片方だけ変えると、`greet` を実行できなくなります。
- **スレッド**: 生成されたサービスは、関数をメインスレッドで呼びます。時間のかかる処理を加えるときは、別のスレッドに切り替えてください。

実行するコマンドは [README](../README.md#appfunctions-の動作確認) にあります。

## 6. 設計の理由

コミット、PR、コードのコメントで経緯を確認できたものをまとめます。

| 決めたこと | 理由 | 経緯 |
| --- | --- | --- |
| 機能ごとにモジュールを分ける | 機能同士の境界をはっきりさせ、変更した部分だけをビルドするため | [#4](https://github.com/rand16/GeminiApp/issues/4)、[#11](https://github.com/rand16/GeminiApp/pull/11) |
| UiState 用の共通モジュールを作らない | UiState は、それぞれの画面だけで使うため | [#12](https://github.com/rand16/GeminiApp/pull/12) |
| AI の SDK を `:core:data` に閉じ込める | ViewModel や画面を、SDK の型から切り離すため | [#8](https://github.com/rand16/GeminiApp/pull/8)、[#11](https://github.com/rand16/GeminiApp/pull/11) |
| ViewModel を `:app` で生成し、画面に引数で渡す | 機能モジュールが `:app` に依存しないようにするため | [#11](https://github.com/rand16/GeminiApp/pull/11) |
| Repository が `modelProvider` を受け取る | 単体テストで、SDK を偽物に置き換えるため | [#8](https://github.com/rand16/GeminiApp/pull/8) |
| Cloud AI のモデルを `gemini-3.8-flash` に固定する | `-latest` は公式ドキュメントで非推奨で、実機でも時間切れになったため | [#8](https://github.com/rand16/GeminiApp/pull/8) |
| Cloud AI の待ち時間の上限を60秒にする | SDK の初期値の180秒では長すぎるため | [#8](https://github.com/rand16/GeminiApp/pull/8) |
| 成功した回答も保存する | プロセス終了後に、同じ要求を送り直さなくて済むようにするため | [#8](https://github.com/rand16/GeminiApp/pull/8) |

Repository と ViewModel は、Hilt や Koin を使わず、`AppContainer` と `AppViewModelProvider` で手動で組み立てています（[#12](https://github.com/rand16/GeminiApp/pull/12)）。#4 の当初の案では Hilt か Koin を使う予定でしたが、変更した理由は記録に残っていません。

## 7. 変更するときの見どころ

| やりたいこと | 見るファイル |
| --- | --- |
| Cloud AI のモデルや待ち時間を変える | `FirebaseCloudAiRepository` の `MODEL_NAME`、`REQUEST_TIMEOUT_MILLIS` |
| 見本画像を変える | `CloudAiUiState.kt` の `sampleImages`、`:feature:cloud` の画像と文言 |
| エラーの案内文を変える | `:core:ui` の `strings.xml`。`Unavailable` は各機能の `strings.xml` |
| エラーの分類を変える | 各 Repository の `toAiException()` |
| エラーの種類を増やす | `AiException`、各 ViewModel の `messageRes`、文言 |
| 復元する状態を増やす | 各 ViewModel の `savedStateHandle` を使う箇所 |
| AppFunctions の関数を増やす | `MyAppFunctionService`。アプリの説明が変わるなら `app_metadata.xml` も |
| ライブラリの版を変える | `gradle/libs.versions.toml` |
| 全モジュールの SDK の版などを変える | `build-logic` の convention plugin |

### タブを追加する手順

1. `:feature:<名前>` を作り、`settings.gradle.kts` に追加する。`build.gradle.kts` は次のように書く

   ```kotlin
   plugins {
       id("geminiapp.android.feature")
   }

   android {
       namespace = "com.example.geminiapp.feature.<名前>"
   }

   dependencies {
       // Repository を使う場合
       implementation(project(":core:data"))
       // ViewModel を作る場合
       implementation(libs.androidx.lifecycle.viewmodel.compose)
   }
   ```

2. 画面を作る。状態を持つなら UiState と ViewModel も作る
3. AI の SDK を使うなら、`:core:data` に Repository の interface と実装を作り、`AppContainer` に加える
4. ViewModel を作ったら、`AppViewModelProvider` に生成方法を加える
5. `:app` の `build.gradle.kts` に、新しいモジュールへの依存を加える
6. `TopLevelRoute.kt` にルートを作り、`TOP_LEVEL_ROUTES` に加える
7. `MainActivity` の `entryProvider` で、ルートと画面を対応付ける
8. README の図と表、この文書を更新する

### 動作を確かめるテスト

| 確かめること | テスト |
| --- | --- |
| タブの切り替えと「戻る」 | [`NavigationStateTest`](../app/src/test/java/com/example/geminiapp/navigation/NavigationStateTest.kt) |
| 状態の変化、復元、エラーの文言 | [`OnDeviceAiViewModelTest`](../feature/ondevice/src/test/java/com/example/geminiapp/feature/ondevice/OnDeviceAiViewModelTest.kt)、[`CloudAiViewModelTest`](../feature/cloud/src/test/java/com/example/geminiapp/feature/cloud/CloudAiViewModelTest.kt) |
| SDK の呼び出しと例外の変換 | [`MlKitOnDeviceAiRepositoryTest`](../core/data/src/test/java/com/example/geminiapp/data/MlKitOnDeviceAiRepositoryTest.kt)、[`FirebaseCloudAiRepositoryTest`](../core/data/src/test/java/com/example/geminiapp/data/FirebaseCloudAiRepositoryTest.kt) |

AppFunctions の自動テストはありません。README のコマンドで確認します。
