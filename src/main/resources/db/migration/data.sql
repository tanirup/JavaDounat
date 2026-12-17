-- 統合版初期データ（再実行しても重複しないよう、存在しない場合だけ挿入する）

-- 開発時に登録されたテスト商品を既存DBから削除
DELETE FROM items WHERE LOWER(TRIM(name)) = 'test';

-- 既存DB（settlement側）のプレースホルダ画像を、同梱の実画像へ差し替え
UPDATE items SET image_url = '/images/strawberry_glazed_donut.png' WHERE name = 'ストロベリー' AND image_url LIKE 'https://placehold.co%';
UPDATE items SET image_url = '/images/chocolate_glazed_donut.png' WHERE name = 'チョコレート' AND image_url LIKE 'https://placehold.co%';
UPDATE items SET image_url = '/images/old_fashioned_donut.png' WHERE name = 'オールドファッション' AND image_url LIKE 'https://placehold.co%';
UPDATE items SET image_url = '/images/matcha_glazed_donut.png' WHERE name = '抹茶' AND image_url LIKE 'https://placehold.co%';
UPDATE items SET image_url = '/images/caramel_custard_donut.png' WHERE name = 'カスタード' AND image_url LIKE 'https://placehold.co%';
UPDATE items SET image_url = '/images/sugar_glazed_bomboloni.png' WHERE name = 'シュガー' AND image_url LIKE 'https://placehold.co%';
UPDATE items SET image_url = '/images/honey_glazed_donut.png' WHERE name = 'プレーン' AND image_url LIKE 'https://placehold.co%';
UPDATE items SET image_url = '/images/caramel_sugar_donut.png' WHERE name = 'キャラメル' AND image_url LIKE 'https://placehold.co%';

-- カテゴリーデータ
INSERT INTO categories (name)
SELECT 'ドーナツ' WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'ドーナツ');

-- 商品データ（8種類のドーナツ、画像は同梱の実画像を使用）
INSERT INTO items (category_id, name, description, price, stock_quantity, is_recommended, allergen_info_verified, image_url)
SELECT (SELECT id FROM categories WHERE name = 'ドーナツ'), 'ストロベリー', '甘酸っぱいいちごチョコがかかった人気ドーナツ', 240, 50, 1, FALSE, '/images/strawberry_glazed_donut.png'
WHERE NOT EXISTS (SELECT 1 FROM items WHERE name = 'ストロベリー');
INSERT INTO items (category_id, name, description, price, stock_quantity, is_recommended, allergen_info_verified, image_url)
SELECT (SELECT id FROM categories WHERE name = 'ドーナツ'), 'チョコレート', '濃厚なチョコレートをコーティングしました', 220, 50, 1, FALSE, '/images/chocolate_glazed_donut.png'
WHERE NOT EXISTS (SELECT 1 FROM items WHERE name = 'チョコレート');
INSERT INTO items (category_id, name, description, price, stock_quantity, is_recommended, allergen_info_verified, image_url)
SELECT (SELECT id FROM categories WHERE name = 'ドーナツ'), 'オールドファッション', 'サクサク食感が楽しめる定番のドーナツ', 200, 50, 1, FALSE, '/images/old_fashioned_donut.png'
WHERE NOT EXISTS (SELECT 1 FROM items WHERE name = 'オールドファッション');
INSERT INTO items (category_id, name, description, price, stock_quantity, is_recommended, allergen_info_verified, image_url)
SELECT (SELECT id FROM categories WHERE name = 'ドーナツ'), '抹茶', '香り高い抹茶チョコをたっぷりかけた一品', 250, 50, 1, FALSE, '/images/matcha_glazed_donut.png'
WHERE NOT EXISTS (SELECT 1 FROM items WHERE name = '抹茶');
INSERT INTO items (category_id, name, description, price, stock_quantity, is_recommended, allergen_info_verified, image_url)
SELECT (SELECT id FROM categories WHERE name = 'ドーナツ'), 'カスタード', 'なめらかなカスタードクリームがたっぷり', 260, 50, 1, FALSE, '/images/caramel_custard_donut.png'
WHERE NOT EXISTS (SELECT 1 FROM items WHERE name = 'カスタード');
INSERT INTO items (category_id, name, description, price, stock_quantity, is_recommended, allergen_info_verified, image_url)
SELECT (SELECT id FROM categories WHERE name = 'ドーナツ'), 'シュガー', 'シンプルな甘さがクセになる味わい', 210, 50, 1, FALSE, '/images/sugar_glazed_bomboloni.png'
WHERE NOT EXISTS (SELECT 1 FROM items WHERE name = 'シュガー');
INSERT INTO items (category_id, name, description, price, stock_quantity, is_recommended, allergen_info_verified, image_url)
SELECT (SELECT id FROM categories WHERE name = 'ドーナツ'), 'プレーン', '素材の味をそのまま楽しめるシンプルなドーナツ', 200, 50, 1, FALSE, '/images/honey_glazed_donut.png'
WHERE NOT EXISTS (SELECT 1 FROM items WHERE name = 'プレーン');
INSERT INTO items (category_id, name, description, price, stock_quantity, is_recommended, allergen_info_verified, image_url)
SELECT (SELECT id FROM categories WHERE name = 'ドーナツ'), 'キャラメル', 'ほろ苦いキャラメルソースが絶妙なドーナツ', 240, 50, 1, FALSE, '/images/caramel_sugar_donut.png'
WHERE NOT EXISTS (SELECT 1 FROM items WHERE name = 'キャラメル');

-- 管理者データ（settlement側）
INSERT INTO admins (username, password)
SELECT 'admin', 'donut123' WHERE NOT EXISTS (SELECT 1 FROM admins WHERE username = 'admin');
