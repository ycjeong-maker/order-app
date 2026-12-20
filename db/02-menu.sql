SET NAMES utf8mb4;

-- 메뉴 추가 (이미 있으면 건너뜀 → 여러 번 실행해도 안전)
INSERT INTO products (name, price)
SELECT '콜드브루', 4500 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = '콜드브루');

INSERT INTO products (name, price)
SELECT '바닐라라떼', 4500 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = '바닐라라떼');

INSERT INTO products (name, price)
SELECT '버터 크루아상', 3800 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = '버터 크루아상');
