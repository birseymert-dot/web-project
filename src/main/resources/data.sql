-- MealScore initial data (seed).
-- Loads 1 admin account, 8 students, 30 meals, two weeks of menus (last week and this week,
-- Monday-Friday) and sample ratings for the days that have already been served.
-- The ~130 Turkish catalog items are loaded from turkish-meals.json by CatalogLoader (Java).
--
-- Runs on every start (after schema.sql). Each INSERT only runs while its table is empty,
-- so existing data is never duplicated. Dates are calculated from CURRENT_DATE, so the demo
-- always shows current menus. Only SQL that works on both MySQL 8 and H2 (MySQL mode) is used.
--
-- Demo accounts:  admin@mealscore.edu.tr / Admin12345
--                 ayse.yilmaz@ogr.mealscore.edu.tr (and 7 more students) / Student123
-- Meal photos: all from TheMealDB (https://www.themealdb.com), the same external API the admin
-- panel uses for "External Meal Search", so every photo has the same style.

-- ------------------------------------------------------------------ users
INSERT INTO users (name, email, password_hash, role, created_at)
SELECT s.name, s.email, s.password_hash, s.role, LOCALTIMESTAMP - INTERVAL '30' DAY
FROM (
    SELECT 'MealScore Admin' AS name, 'admin@mealscore.edu.tr' AS email,
           '$2a$10$YMl6Fd5H4sWW1eruBhXKEOs9FO/kRlaesX8A.Yz336XPovaEb02lK' AS password_hash, 'ADMIN' AS role
    UNION ALL SELECT 'Ayşe Yılmaz',   'ayse.yilmaz@ogr.mealscore.edu.tr',   '$2a$10$TKhSbXeuFetHi4lzLDQH7OkZ9T4E0vGPNTCqBL3pV0yglO2bbCnTq', 'USER'
    UNION ALL SELECT 'Mehmet Kaya',   'mehmet.kaya@ogr.mealscore.edu.tr',   '$2a$10$TKhSbXeuFetHi4lzLDQH7OkZ9T4E0vGPNTCqBL3pV0yglO2bbCnTq', 'USER'
    UNION ALL SELECT 'Zeynep Arslan', 'zeynep.arslan@ogr.mealscore.edu.tr', '$2a$10$TKhSbXeuFetHi4lzLDQH7OkZ9T4E0vGPNTCqBL3pV0yglO2bbCnTq', 'USER'
    UNION ALL SELECT 'Ahmet Demir',   'ahmet.demir@ogr.mealscore.edu.tr',   '$2a$10$TKhSbXeuFetHi4lzLDQH7OkZ9T4E0vGPNTCqBL3pV0yglO2bbCnTq', 'USER'
    UNION ALL SELECT 'Elif Şahin',    'elif.sahin@ogr.mealscore.edu.tr',    '$2a$10$TKhSbXeuFetHi4lzLDQH7OkZ9T4E0vGPNTCqBL3pV0yglO2bbCnTq', 'USER'
    UNION ALL SELECT 'Can Öztürk',    'can.ozturk@ogr.mealscore.edu.tr',    '$2a$10$TKhSbXeuFetHi4lzLDQH7OkZ9T4E0vGPNTCqBL3pV0yglO2bbCnTq', 'USER'
    UNION ALL SELECT 'Deniz Aydın',   'deniz.aydin@ogr.mealscore.edu.tr',   '$2a$10$TKhSbXeuFetHi4lzLDQH7OkZ9T4E0vGPNTCqBL3pV0yglO2bbCnTq', 'USER'
    UNION ALL SELECT 'Selin Koç',     'selin.koc@ogr.mealscore.edu.tr',     '$2a$10$TKhSbXeuFetHi4lzLDQH7OkZ9T4E0vGPNTCqBL3pV0yglO2bbCnTq', 'USER'
) s
WHERE NOT EXISTS (SELECT 1 FROM users);

-- ------------------------------------------------------------------ meals (30)
-- 7 soups, 9 main dishes, 9 side dishes, 5 desserts. Name, category and calories come from the
-- Turkish catalog (turkish-meals.json); each photo is the matching dish on TheMealDB.
INSERT INTO meals (name, category, calories, image_url, description, allergens, is_active)
SELECT s.name, s.category, s.calories, s.image_url, s.description, s.allergens, TRUE
FROM (
    -- soups
    SELECT 'Domates Çorbası' AS name, 'SOUP' AS category, 140 AS calories,
           'https://www.themealdb.com/images/media/meals/stpuws1511191310.jpg' AS image_url,
           'Taze domates ve az miktarda süt ile hazırlanan kremalı çorba.' AS description, 'LACTOSE' AS allergens
    UNION ALL SELECT 'Mercimek Çorbası', 'SOUP', 180, 'https://www.themealdb.com/images/media/meals/58oia61564916529.jpg',
           'Kırmızı mercimek, soğan ve havuçla hazırlanan klasik çorba. Limonla servis edilir.', NULL
    UNION ALL SELECT 'Brokoli Çorbası', 'SOUP', 150, 'https://www.themealdb.com/images/media/meals/tvvxpv1511191952.jpg',
           'Brokoli, patates ve az krema ile hazırlanan kremalı çorba.', 'LACTOSE'
    UNION ALL SELECT 'Mısır Çorbası', 'SOUP', 170, 'https://www.themealdb.com/images/media/meals/yf5eyw1783804464.jpg',
           'Tatlı mısır, süt ve tereyağı ile hazırlanan kremalı çorba.', 'LACTOSE'
    UNION ALL SELECT 'Balkabağı Çorbası', 'SOUP', 150, 'https://www.themealdb.com/images/media/meals/1brbso1763585098.jpg',
           'Fırınlanmış balkabağı, havuç ve zencefille hazırlanan kadifemsi çorba.', NULL
    UNION ALL SELECT 'Bezelye Çorbası', 'SOUP', 160, 'https://www.themealdb.com/images/media/meals/xxtsvx1511814083.jpg',
           'Kuru bezelye, havuç ve soğanla hazırlanan doyurucu çorba.', NULL
    UNION ALL SELECT 'Tavuk Suyu Çorbası', 'SOUP', 130, 'https://www.themealdb.com/images/media/meals/lx1kkj1593349302.jpg',
           'Tavuk suyunda tel şehriye, havuç ve maydanozla hazırlanan çorba.', 'GLUTEN'
    -- main dishes
    UNION ALL SELECT 'Tavuk Sote', 'MAIN', 420, 'https://www.themealdb.com/images/media/meals/wruvqv1511880994.jpg',
           'Tavuk, biber, domates ve soğanla sotelenerek hazırlanır.', NULL
    UNION ALL SELECT 'Sulu Köfte', 'MAIN', 380, 'https://www.themealdb.com/images/media/meals/8rfd4q1764112993.jpg',
           'Domates soslu, baharatlı sulu köfte.', 'GLUTEN'
    UNION ALL SELECT 'Patates Musakka', 'MAIN', 400, 'https://www.themealdb.com/images/media/meals/08ez421782683409.jpg',
           'Patates ve kıymanın fırında katman katman pişirilmesiyle hazırlanır.', 'LACTOSE'
    UNION ALL SELECT 'Fırın Tavuk', 'MAIN', 420, 'https://www.themealdb.com/images/media/meals/nlxald1764112200.jpg',
           'Baharatlarla marine edilmiş tavuk, fırında sebzelerle pişirilir.', NULL
    UNION ALL SELECT 'Kıymalı Makarna', 'MAIN', 520, 'https://www.themealdb.com/images/media/meals/sutysw1468247559.jpg',
           'Kıymalı domates soslu spagetti.', 'GLUTEN'
    UNION ALL SELECT 'İmam Bayıldı', 'MAIN', 300, 'https://www.themealdb.com/images/media/meals/ampz9v1763787134.jpg',
           'Soğan, domates ve sarımsakla doldurulmuş, zeytinyağında pişmiş patlıcan.', NULL
    UNION ALL SELECT 'Tavuk Şiş', 'MAIN', 380, 'https://www.themealdb.com/images/media/meals/3um6il1763794322.jpg',
           'Baharatlarla marine edilip ızgarada pişirilmiş tavuk şiş.', NULL
    UNION ALL SELECT 'Mantı', 'MAIN', 520, 'https://www.themealdb.com/images/media/meals/oemdp11779556068.jpg',
           'Kıymalı mantı, sarımsaklı yoğurt ve tereyağlı sos ile.', 'GLUTEN,LACTOSE'
    UNION ALL SELECT 'Lahmacun', 'MAIN', 430, 'https://www.themealdb.com/images/media/meals/tqd3ac1763786065.jpg',
           'İnce hamur üzerine kıymalı harç; limon ve yeşillikle servis edilir.', 'GLUTEN'
    -- side dishes
    UNION ALL SELECT 'Şehriyeli Pirinç Pilavı', 'SIDE', 260, 'https://www.themealdb.com/images/media/meals/xw1ruy1763786501.jpg',
           'Tereyağında kavrulmuş arpa şehriyeli pirinç pilavı.', 'GLUTEN,LACTOSE'
    UNION ALL SELECT 'Çoban Salata', 'SIDE', 70, 'https://www.themealdb.com/images/media/meals/bqx8mc1782684286.jpg',
           'Domates, salatalık, biber ve soğanla hazırlanan zeytinyağlı salata.', NULL
    UNION ALL SELECT 'Cacık', 'SIDE', 90, 'https://www.themealdb.com/images/media/meals/16zbeu1763789342.jpg',
           'Yoğurt, salatalık, sarımsak ve naneyle hazırlanan soğuk meze.', 'LACTOSE'
    UNION ALL SELECT 'Fırın Patates', 'SIDE', 220, 'https://www.themealdb.com/images/media/meals/qywups1511796761.jpg',
           'İnce dilimlenmiş patatesin fırında pişirilmesiyle hazırlanır.', NULL
    UNION ALL SELECT 'Rus Salatası', 'SIDE', 260, 'https://www.themealdb.com/images/media/meals/ebvuir1699013665.jpg',
           'Patates, havuç, bezelye, turşu ve mayonezle hazırlanan salata.', NULL
    UNION ALL SELECT 'Patates Salatası', 'SIDE', 180, 'https://www.themealdb.com/images/media/meals/5q88l31784664151.jpg',
           'Haşlanmış patates, taze soğan ve maydanozla hazırlanan salata.', NULL
    UNION ALL SELECT 'Zeytinyağlı Taze Fasulye', 'SIDE', 180, 'https://www.themealdb.com/images/media/meals/21yc5s1760524759.jpg',
           'Taze fasulye, domates ve soğanla zeytinyağında pişirilir, soğuk servis edilir.', NULL
    UNION ALL SELECT 'Zeytinyağlı Yaprak Sarma', 'SIDE', 230, 'https://www.themealdb.com/images/media/meals/oga0ax1780089591.jpg',
           'Asma yaprağına sarılmış baharatlı pirinç; limonla servis edilir.', NULL
    UNION ALL SELECT 'Peynirli Börek', 'SIDE', 300, 'https://www.themealdb.com/images/media/meals/oal8x31764119345.jpg',
           'Beyaz peynirli, çıtır yufka böreği.', 'GLUTEN,LACTOSE'
    -- desserts
    UNION ALL SELECT 'Krem Karamel', 'DESSERT', 230, 'https://www.themealdb.com/images/media/meals/0s80wo1764374393.jpg',
           'Karamel soslu, fırında pişirilmiş sütlü tatlı.', 'LACTOSE'
    UNION ALL SELECT 'Baklava', 'DESSERT', 380, 'https://www.themealdb.com/images/media/meals/ytme8t1764111401.jpg',
           'İnce yufka katları arasında cevizle hazırlanan şerbetli tatlı.', 'GLUTEN,LACTOSE,NUTS'
    UNION ALL SELECT 'Cevizli Kek', 'DESSERT', 300, 'https://www.themealdb.com/images/media/meals/towo9c1763814590.jpg',
           'Ceviz, hurma ve balla hazırlanan kek.', 'GLUTEN,LACTOSE,NUTS'
    UNION ALL SELECT 'Islak Kek', 'DESSERT', 330, 'https://www.themealdb.com/images/media/meals/yypvst1511386427.jpg',
           'Kakaolu, çikolata soslu ıslak kek.', 'GLUTEN,LACTOSE'
    UNION ALL SELECT 'Havuçlu Kek', 'DESSERT', 320, 'https://www.themealdb.com/images/media/meals/vrspxv1511722107.jpg',
           'Havuç, tarçın ve cevizle hazırlanan kek.', 'GLUTEN,NUTS'
) s
WHERE NOT EXISTS (SELECT 1 FROM meals);

-- ------------------------------------------------------------------ menus: two weeks, Monday-Friday
-- b.monday = Monday of the current week; days 0-4 = last week, days 5-9 = this week.
INSERT INTO menus (menu_date)
SELECT CASE o.n
           WHEN 0 THEN b.monday - INTERVAL '7' DAY
           WHEN 1 THEN b.monday - INTERVAL '6' DAY
           WHEN 2 THEN b.monday - INTERVAL '5' DAY
           WHEN 3 THEN b.monday - INTERVAL '4' DAY
           WHEN 4 THEN b.monday - INTERVAL '3' DAY
           WHEN 5 THEN b.monday
           WHEN 6 THEN b.monday + INTERVAL '1' DAY
           WHEN 7 THEN b.monday + INTERVAL '2' DAY
           WHEN 8 THEN b.monday + INTERVAL '3' DAY
           ELSE b.monday + INTERVAL '4' DAY
       END
FROM (SELECT 0 AS n UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
      UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) o
CROSS JOIN (
    -- days since Monday 2024-01-01, MOD 7: 0 = Monday ... 6 = Sunday
    -- (DAYOFWEEK is not used because its result depends on the locale in some databases)
    SELECT CASE MOD(TIMESTAMPDIFF(DAY, DATE '2024-01-01', CURRENT_DATE), 7)
               WHEN 0 THEN CURRENT_DATE
               WHEN 1 THEN CURRENT_DATE - INTERVAL '1' DAY
               WHEN 2 THEN CURRENT_DATE - INTERVAL '2' DAY
               WHEN 3 THEN CURRENT_DATE - INTERVAL '3' DAY
               WHEN 4 THEN CURRENT_DATE - INTERVAL '4' DAY
               WHEN 5 THEN CURRENT_DATE - INTERVAL '5' DAY
               ELSE CURRENT_DATE - INTERVAL '6' DAY
           END AS monday
) b
WHERE NOT EXISTS (SELECT 1 FROM menus);

-- ------------------------------------------------------------------ menu_meals: the dishes of each day
-- day n = n-th menu by date (0 = Monday of last week).
INSERT INTO menu_meals (menu_id, meal_id)
SELECT mn.id, m.id
FROM menus mn
JOIN (
              SELECT 0 AS n, 'Mercimek Çorbası' AS soup, 'Tavuk Sote' AS main, 'Şehriyeli Pirinç Pilavı' AS side, 'Krem Karamel' AS dessert
    UNION ALL SELECT 1, 'Domates Çorbası',    'Sulu Köfte',      'Çoban Salata',             'Baklava'
    UNION ALL SELECT 2, 'Brokoli Çorbası',    'Patates Musakka', 'Cacık',                    'Cevizli Kek'
    UNION ALL SELECT 3, 'Mısır Çorbası',      'Fırın Tavuk',     'Fırın Patates',            'Islak Kek'
    UNION ALL SELECT 4, 'Balkabağı Çorbası',  'Kıymalı Makarna', 'Rus Salatası',             'Havuçlu Kek'
    UNION ALL SELECT 5, 'Bezelye Çorbası',    'İmam Bayıldı',    'Şehriyeli Pirinç Pilavı',  'Krem Karamel'
    UNION ALL SELECT 6, 'Tavuk Suyu Çorbası', 'Tavuk Şiş',       'Patates Salatası',         'Baklava'
    UNION ALL SELECT 7, 'Mercimek Çorbası',   'Mantı',           'Zeytinyağlı Taze Fasulye', 'Cevizli Kek'
    UNION ALL SELECT 8, 'Domates Çorbası',    'Lahmacun',        'Zeytinyağlı Yaprak Sarma', 'Islak Kek'
    UNION ALL SELECT 9, 'Brokoli Çorbası',    'Sulu Köfte',      'Peynirli Börek',           'Havuçlu Kek'
) p ON p.n = (SELECT COUNT(*) FROM menus m2 WHERE m2.menu_date < mn.menu_date)
JOIN meals m ON m.name IN (p.soup, p.main, p.side, p.dessert)
WHERE NOT EXISTS (SELECT 1 FROM menu_meals);

-- ------------------------------------------------------------------ sample ratings
-- About 60% of the students rate each dish of every day up to today. Scores and comments are
-- spread with MOD() so the data is the same on every installation.
INSERT INTO ratings (user_id, meal_id, menu_id, score, comment, created_at)
SELECT x.user_id, x.meal_id, x.menu_id, x.score,
       CASE
           WHEN x.pick >= 3 THEN NULL
           WHEN x.score >= 4 THEN CASE x.pick
                                      WHEN 0 THEN 'Çok lezzetliydi, ellerinize sağlık!'
                                      WHEN 1 THEN 'Sıcak ve taze geldi, harika.'
                                      ELSE 'Porsiyon doyurucuydu.'
                                  END
           WHEN x.score = 3 THEN CASE x.pick
                                     WHEN 0 THEN 'Fena değildi ama biraz tuzsuzdu.'
                                     WHEN 1 THEN 'Ortalama bir lezzet.'
                                     ELSE 'Porsiyon biraz küçüktü.'
                                 END
           ELSE CASE x.pick
                    WHEN 0 THEN 'Bugün biraz fazla tuzluydu.'
                    WHEN 1 THEN 'Soğuk geldi, beğenmedim.'
                    ELSE 'Yağı çok fazlaydı.'
                END
       END,
       LEAST(CASE MOD(x.user_id, 4)
                 WHEN 0 THEN CAST(x.menu_date AS DATETIME) + INTERVAL '725' MINUTE
                 WHEN 1 THEN CAST(x.menu_date AS DATETIME) + INTERVAL '752' MINUTE
                 WHEN 2 THEN CAST(x.menu_date AS DATETIME) + INTERVAL '781' MINUTE
                 ELSE CAST(x.menu_date AS DATETIME) + INTERVAL '808' MINUTE
             END, LOCALTIMESTAMP)
FROM (
    SELECT u.id AS user_id, m.id AS meal_id, mn.id AS menu_id, mn.menu_date,
           -- each meal has a "base taste" of 2..5 stars; students differ by -1..+1
           LEAST(5, GREATEST(1, 2 + MOD(m.id * 7, 4) + MOD(u.id * 7 + mn.id * 3 + m.id, 3) - 1)) AS score,
           MOD(u.id * 5 + m.id * 3 + mn.id, 7) AS pick
    FROM users u
    CROSS JOIN menus mn
    JOIN menu_meals mm ON mm.menu_id = mn.id
    JOIN meals m ON m.id = mm.meal_id
    WHERE u.role = 'USER'
      AND mn.menu_date <= CURRENT_DATE
      AND MOD(u.id * 7 + m.id * 3 + mn.id * 11, 10) < 6
) x
WHERE NOT EXISTS (SELECT 1 FROM ratings);
