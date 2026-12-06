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
-- Meal photos: Wikimedia Commons (free licences, see README).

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
INSERT INTO meals (name, category, calories, image_url, description, allergens, is_active)
SELECT s.name, s.category, s.calories, s.image_url, s.description, s.allergens, TRUE
FROM (
    -- soups
    SELECT 'Ezogelin Çorbası' AS name, 'SOUP' AS category, 170 AS calories,
           'https://thumb.wikimedia.org/wikipedia/commons/thumb/9/9a/Ezogelin_soup%2C_bread%2C_and_water.jpg/960px-Ezogelin_soup%2C_bread%2C_and_water.jpg' AS image_url,
           'Kırmızı mercimek, bulgur ve pirinçle hazırlanan, nane ve pul biberli çorba.' AS description, 'GLUTEN' AS allergens
    UNION ALL SELECT 'Mercimek Çorbası', 'SOUP', 180, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/7/7e/Mercimek_soup_Istanbul.jpg/960px-Mercimek_soup_Istanbul.jpg',
           'Kırmızı mercimek, soğan ve havuçla hazırlanan klasik çorba. Limonla servis edilir.', NULL
    UNION ALL SELECT 'Yayla Çorbası', 'SOUP', 160, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/4/44/Yayla_chorba.jpg/960px-Yayla_chorba.jpg',
           'Yoğurt, pirinç ve naneyle hazırlanan hafif ve ekşimsi çorba.', 'LACTOSE'
    UNION ALL SELECT 'Tarhana Çorbası', 'SOUP', 150, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/b/b2/Tarhana_soup_in_Ankara.jpg/960px-Tarhana_soup_in_Ankara.jpg',
           'Ev yapımı tarhanadan hazırlanan geleneksel çorba.', 'GLUTEN,LACTOSE'
    UNION ALL SELECT 'Domates Çorbası', 'SOUP', 140, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/b/b5/Tomato_soup%2C_Turkish_style.jpg/960px-Tomato_soup%2C_Turkish_style.jpg',
           'Taze domates ve az miktarda süt ile hazırlanır, üzerine kaşar rendesi eklenir.', 'LACTOSE'
    UNION ALL SELECT 'Şehriye Çorbası', 'SOUP', 140, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/a/ac/Tel_sehriye_soup.jpg/960px-Tel_sehriye_soup.jpg',
           'Tavuk suyunda tel şehriye ile hazırlanan çorba.', 'GLUTEN'
    UNION ALL SELECT 'Mantar Çorbası', 'SOUP', 160, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/f/f8/Cream_Mushroom_soup_2.jpg/960px-Cream_Mushroom_soup_2.jpg',
           'Kültür mantarı ve krema ile hazırlanan kremalı çorba.', 'GLUTEN,LACTOSE'
    -- main dishes
    UNION ALL SELECT 'Tavuk Sote', 'MAIN', 420, NULL,
           'Tavuk göğsü, biber, domates ve soğanla sotelenerek hazırlanır.', NULL
    UNION ALL SELECT 'Kuru Fasulye', 'MAIN', 350, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/3/35/Kuru_Fasulye_pilav.jpg/960px-Kuru_Fasulye_pilav.jpg',
           'Kuru fasulye, salça ve soğanla pişirilen geleneksel yemek.', NULL
    UNION ALL SELECT 'Karnıyarık', 'MAIN', 430, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d8/Karn%C4%B1yar%C4%B1k_-_Lunch_at_Yanyali_Fehmi_Lokantasi_%286421044715%29.jpg/960px-Karn%C4%B1yar%C4%B1k_-_Lunch_at_Yanyali_Fehmi_Lokantasi_%286421044715%29.jpg',
           'Kızartılmış patlıcan içine kıymalı harç konularak fırında pişirilir.', NULL
    UNION ALL SELECT 'İzmir Köfte', 'MAIN', 460, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/4/43/Izmir_k%C3%B6fte.jpg/960px-Izmir_k%C3%B6fte.jpg',
           'Fırında patates, biber ve domates soslu köfte.', 'GLUTEN'
    UNION ALL SELECT 'Fırın Tavuk', 'MAIN', 420, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/9/92/Roasted_potatoes_chicken.jpg/960px-Roasted_potatoes_chicken.jpg',
           'Baharatlarla marine edilmiş tavuk but, fırında patatesle pişirilir.', NULL
    UNION ALL SELECT 'Etli Nohut', 'MAIN', 400, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d0/Nohut_yahni.jpg/960px-Nohut_yahni.jpg',
           'Kuşbaşı et ve nohutla hazırlanan sulu yemek.', NULL
    UNION ALL SELECT 'Patlıcan Musakka', 'MAIN', 420, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/a/a8/MussakasMeMelitsanesKePatates01.JPG/960px-MussakasMeMelitsanesKePatates01.JPG',
           'Patlıcan ve kıymanın domates sosuyla fırında pişirilmesiyle hazırlanır.', NULL
    UNION ALL SELECT 'Mantı', 'MAIN', 520, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/c/ca/Kayseride_bir_restoranda_Kayseri_mant%C4%B1s%C4%B1_%28cropped%29.jpg/960px-Kayseride_bir_restoranda_Kayseri_mant%C4%B1s%C4%B1_%28cropped%29.jpg',
           'Kıymalı mantı, sarımsaklı yoğurt ve tereyağlı sos ile.', 'GLUTEN,LACTOSE'
    UNION ALL SELECT 'Tas Kebabı', 'MAIN', 450, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/7/7c/Tas_kebap_%28veal%29.jpg/960px-Tas_kebap_%28veal%29.jpg',
           'Kuşbaşı dana eti, sebzelerle birlikte kendi suyunda pişirilir.', NULL
    -- side dishes
    UNION ALL SELECT 'Pirinç Pilavı', 'SIDE', 250, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/7/7b/Pilaf_of_Turkey_%28as_accompany_dish%29.jpg/960px-Pilaf_of_Turkey_%28as_accompany_dish%29.jpg',
           'Tereyağlı tane tane pirinç pilavı.', 'LACTOSE'
    UNION ALL SELECT 'Bulgur Pilavı', 'SIDE', 220, 'https://upload.wikimedia.org/wikipedia/commons/3/3b/Bulgur_on_plate.jpg',
           'Domates ve biberli bulgur pilavı.', 'GLUTEN'
    UNION ALL SELECT 'Makarna', 'SIDE', 300, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/3/3f/%28Pasta%29_by_David_Adam_Kess_%28pic.2%29.jpg/960px-%28Pasta%29_by_David_Adam_Kess_%28pic.2%29.jpg',
           'Domates soslu makarna.', 'GLUTEN'
    UNION ALL SELECT 'Cacık', 'SIDE', 90, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/2/23/Cacik-1.jpg/960px-Cacik-1.jpg',
           'Yoğurt, salatalık, sarımsak ve naneyle hazırlanan soğuk meze.', 'LACTOSE'
    UNION ALL SELECT 'Mevsim Salata', 'SIDE', 60, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/9/94/Salad_platter.jpg/960px-Salad_platter.jpg',
           'Marul, roka, domates, salatalık ve havuçla hazırlanan salata.', NULL
    UNION ALL SELECT 'Piyaz', 'SIDE', 220, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/9/9b/Piyaz_01.jpg/960px-Piyaz_01.jpg',
           'Kuru fasulye, soğan, maydanoz ve zeytinyağı ile hazırlanan salata.', NULL
    UNION ALL SELECT 'Fırın Patates', 'SIDE', 220, 'https://upload.wikimedia.org/wikipedia/commons/2/2a/Roasted_potatoes_in_bowl.jpg',
           'Baharatlı fırın patates.', NULL
    -- desserts
    UNION ALL SELECT 'Kazandibi', 'DESSERT', 250, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/3/36/Kazandibi_2023.jpg/960px-Kazandibi_2023.jpg',
           'Altı karamelize edilmiş geleneksel sütlü tatlı.', 'LACTOSE'
    UNION ALL SELECT 'Sütlaç', 'DESSERT', 260, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/e/eb/S%C3%BCtla%C3%A7_%28Hamsik%C3%B6y%29.jpg/960px-S%C3%BCtla%C3%A7_%28Hamsik%C3%B6y%29.jpg',
           'Pirinç ve sütle hazırlanan, tarçınla servis edilen tatlı.', 'LACTOSE'
    UNION ALL SELECT 'Revani', 'DESSERT', 320, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/1/14/Revani_with_lemon_zest.jpg/960px-Revani_with_lemon_zest.jpg',
           'İrmikli, şerbetli kek tatlısı.', 'GLUTEN,LACTOSE'
    UNION ALL SELECT 'Şekerpare', 'DESSERT', 350, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/c/cb/Sheqerpare_me_bajame.JPG/960px-Sheqerpare_me_bajame.JPG',
           'Bademli, şerbetli kurabiye tatlısı.', 'GLUTEN,LACTOSE,NUTS'
    UNION ALL SELECT 'Baklava', 'DESSERT', 380, 'https://upload.wikimedia.org/wikipedia/commons/c/c7/Baklava%281%29.png',
           'İnce yufka katları arasında ceviz ile hazırlanan şerbetli tatlı.', 'GLUTEN,LACTOSE,NUTS'
    UNION ALL SELECT 'Mevsim Meyvesi', 'DESSERT', 80, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/2/2f/Culinary_fruits_front_view.jpg/960px-Culinary_fruits_front_view.jpg',
           'Günün taze mevsim meyvesi.', NULL
    UNION ALL SELECT 'Keşkül', 'DESSERT', 240, 'https://thumb.wikimedia.org/wikipedia/commons/thumb/b/bd/Turkish_ke%C5%9Fk%C3%BCl.jpg/960px-Turkish_ke%C5%9Fk%C3%BCl.jpg',
           'Bademli, sütlü ve hindistan cevizli tatlı.', 'LACTOSE,NUTS'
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
              SELECT 0 AS n, 'Mercimek Çorbası' AS soup, 'Tavuk Sote' AS main, 'Pirinç Pilavı' AS side, 'Kazandibi' AS dessert
    UNION ALL SELECT 1, 'Ezogelin Çorbası', 'Kuru Fasulye',     'Bulgur Pilavı', 'Sütlaç'
    UNION ALL SELECT 2, 'Yayla Çorbası',    'Karnıyarık',       'Cacık',         'Revani'
    UNION ALL SELECT 3, 'Tarhana Çorbası',  'İzmir Köfte',      'Piyaz',         'Mevsim Meyvesi'
    UNION ALL SELECT 4, 'Domates Çorbası',  'Fırın Tavuk',      'Makarna',       'Şekerpare'
    UNION ALL SELECT 5, 'Şehriye Çorbası',  'Etli Nohut',       'Pirinç Pilavı', 'Keşkül'
    UNION ALL SELECT 6, 'Mantar Çorbası',   'Patlıcan Musakka', 'Cacık',         'Baklava'
    UNION ALL SELECT 7, 'Mercimek Çorbası', 'Mantı',            'Mevsim Salata', 'Sütlaç'
    UNION ALL SELECT 8, 'Ezogelin Çorbası', 'Tas Kebabı',       'Bulgur Pilavı', 'Kazandibi'
    UNION ALL SELECT 9, 'Yayla Çorbası',    'Tavuk Sote',       'Fırın Patates', 'Revani'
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
