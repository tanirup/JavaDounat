# 統合メモ（JavaDounat-merged）

`JavaDounat-feature-settlement` をベースに、`JavaDounat-feature-2026-11-26`（以下「2026側」）にだけある機能を取り込んだ統合版です。

## settlement側から引き継いだもの（ベース）
- 疑似決済フロー：カート → `/checkout` → `/checkout/complete`（決済完了で在庫を減らし、注文履歴を保存）
- 注文完了画面 `/order-complete`（ビュー名 `order-complete`）
- 管理者画面一式：`/admin/login`、ダッシュボード、注文履歴、発注履歴、在庫管理・発注（発注で在庫が増え、発注履歴を保存）
- ファイル保存の H2 DB（`./data/donutdb`、再起動しても在庫・履歴を保持）
- パッケージ構成 `controller / model / repository`

## 2026側から取り込んだもの
- 会員登録（`/register`・`/signup`、BCryptでパスワードをハッシュ化、登録後自動ログイン）
- 会員ログイン／ログアウト（Spring Security、ログイン画面 `/login`）
- プロフィール編集（`/profile`：名前・メール・誕生日・電話番号。メール変更時は再ログイン）
- アバター画像（プロフィールで画像を調整して保存、ヘッダーのアイコンに反映。`users.avatar_data / avatar_version`）
- 商品詳細ページ（`/items/{id}`：数量選択・小計表示・アレルギー情報表示）
- アレルギー情報（確認済みの商品はDBの登録情報を表示、未確認の商品は参考情報と明記して表示）
- カートの数量ルール（`CartPolicy`：1商品あたり最大10個かつ在庫数以内。追加・変更時に検証）
- 共通ヘッダー（ハンバーガーメニュー、ログイン状態とプロフィールアイコンの表示）
- CSRFトークン切れ時のリカバリ（古いフォームの再送を防ぎ、対象画面へ戻す）
- 商品画像（同梱の実画像 `/images/*.png`）
- テスト一式（登録・ログイン導線・プロフィール・アバター・商品詳細）と `DEVELOPMENT.md`

## 競合した箇所と統合方針
| 箇所 | settlement側 | 2026側 | 統合方針 |
|---|---|---|---|
| パッケージ構成 | `controller/model/repository` のサブパッケージ | フラット | settlement側の構成に統一し、2026側のクラスを振り分け（`config`/`service` を追加） |
| `Item` | 在庫・おすすめ等の基本項目 | `allergenInfoVerified` を追加 | 1クラスに統合し、アレルギー確認フラグを追加 |
| カート追加・変更 | 検証なしで追加 | `CartPolicy` で数量検証 | 2026側の検証付き処理を採用し、その後に決済へ進める流れは settlement 側を維持 |
| 商品一覧 | モーダルで詳細表示 | 詳細ページへリンク | テスト仕様に合わせ詳細ページ方式を採用（モーダルの `openModal` は廃止） |
| `application.properties` | ファイルDB、`sql.init.mode=never` | メモリDB、`mode=always` | ファイルDBを採用しつつ、スキーマ・初期データを冪等化して `mode=always` でも安全に再実行できるようにした |
| DBスキーマ | `admins` / `orders` あり、アバター・アレルギー列なし | アバター列・アレルギー確認列あり | 両方を統合。既存DB向けに `ADD COLUMN IF NOT EXISTS` で移行 |
| 商品画像 | placehold.co のURL | 同梱PNG | 同梱PNGを採用。既存DBの placehold URL は初期データ側で実画像へ差し替える |
| Javaバージョン | 21 | 17 | 21（settlement側）に統一 |
| CSS | `donut-cafe.css`（決済・管理者） | 各画面用CSS一式 | 両方を保持。共通 `style.css` は2026側（セッション通知のスタイルを含む）を採用 |

## 注意点
- 管理者ログイン（`/admin/login`）は settlement 側の簡易ログイン（セッション方式）のままです。会員ログイン（Spring Security）とは別系統です。
- 会員登録・ログインまわりは Spring Security の CSRF 保護が全体にかかります。各画面のフォームは Thymeleaf の `th:action` 経由なのでトークンは自動で付きます。
- テストはメモリDBで実行されます（各テストクラスが `spring.datasource.url` を上書き）。

## 検証結果（統合後に実施）
- `./mvnw test`：全40テスト成功（2026側の既存テスト38件＋settlement側の決済・管理者テスト2件を新規追加）
  - 内訳：Registration 11 / Avatar 7 / Profile 7 / ItemDetail 9 / LoginNavigation 3 / Settlement 2 / Context 1
- 実DB（settlement側の `data/donutdb`）で起動確認：主要ページ（`/`, `/items`, `/items/{id}`, `/login`, `/register`, `/cart`, `/admin/login`）が200応答、空カートでの `/checkout` はカートへリダイレクト
- 既存DBへの移行確認：`users` にアバター列、`items` にアレルギー確認列が追加され、商品画像URLは placehold から同梱画像へ差し替え済み
- 再起動の冪等性確認：2回起動しても商品8件・管理者1件のまま重複なし
