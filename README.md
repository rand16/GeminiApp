# GeminiApp

Android で Gemini を使う方法を試すためのデモアプリです。Kotlin と Jetpack Compose で作っています。

| タブ | 内容 |
| --- | --- |
| On-Device AI | 端末内の Gemini Nano で、文章から回答を生成する（ML Kit GenAI） |
| Cloud AI | クラウドの Gemini Flash で、画像と文章から回答を生成する（Firebase AI） |
| AppFunctions | アプリの機能を Android に公開する仕組みを紹介する |

## モジュール構成

機能ごとにモジュールを分けています。矢印は「依存する側 → 依存される側」を表します。

```mermaid
graph TD
    app[":app"]
    subgraph feature
        ondevice[":feature:ondevice"]
        cloud[":feature:cloud"]
        appfunctions[":feature:appfunctions"]
    end
    subgraph core
        data[":core:data"]
        ui[":core:ui"]
    end
    app --> ondevice & cloud & appfunctions
    app --> data & ui
    ondevice --> data & ui
    cloud --> data & ui
    appfunctions --> ui
```

テスト専用の `:core:testing` は、図では省略しています。

| モジュール | 役割 |
| --- | --- |
| `:app` | アプリの起動、画面遷移、Repository と ViewModel の生成 |
| `:feature:ondevice` | On-Device AI の画面と ViewModel |
| `:feature:cloud` | Cloud AI の画面と ViewModel |
| `:feature:appfunctions` | AppFunctions の画面とサービス |
| `:core:data` | AI の SDK を呼び出す Repository と、共通の例外 `AiException` |
| `:core:ui` | テーマと、機能間で共有する文言 |
| `:core:testing` | テスト用の共通部品とライブラリ |

`build-logic` はアプリのモジュールではなく、Gradle の共通設定（convention plugin）を置く場所です。

### 依存のルール

- 依存の向きは `:app → :feature:* → :core:*` とします。`:app` は `:core:*` にも直接依存できます。
- 機能モジュール同士や、機能モジュールから `:app` へは依存しません。
- AI の SDK は `:core:data` の中だけで呼び出します。

モジュールや依存関係を変えたときは、上の図と表も更新してください。
