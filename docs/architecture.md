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
