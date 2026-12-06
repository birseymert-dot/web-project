-- MealScore database schema (MySQL 8).
-- Executed on every start; "IF NOT EXISTS" keeps existing data.

CREATE TABLE IF NOT EXISTS users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          ENUM('USER', 'ADMIN') NOT NULL DEFAULT 'USER',
    created_at    DATETIME NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS meals (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    category    ENUM('SOUP', 'MAIN', 'SIDE', 'DESSERT') NOT NULL,
    calories    INT,
    image_url   VARCHAR(255),
    description VARCHAR(500),
    allergens   VARCHAR(100),            -- comma separated: GLUTEN,LACTOSE,NUTS (optional feature)
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_meals_calories CHECK (calories IS NULL OR calories >= 0)
);

CREATE TABLE IF NOT EXISTS menus (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    menu_date DATE NOT NULL,
    CONSTRAINT uk_menus_menu_date UNIQUE (menu_date)   -- exactly one menu per day (also indexes menu_date)
);

CREATE TABLE IF NOT EXISTS menu_meals (
    menu_id BIGINT NOT NULL,
    meal_id BIGINT NOT NULL,
    PRIMARY KEY (menu_id, meal_id),
    CONSTRAINT fk_menu_meals_menu FOREIGN KEY (menu_id) REFERENCES menus (id) ON DELETE CASCADE,
    CONSTRAINT fk_menu_meals_meal FOREIGN KEY (meal_id) REFERENCES meals (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS ratings (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT NOT NULL,
    meal_id    BIGINT NOT NULL,
    menu_id    BIGINT NOT NULL,
    score      TINYINT NOT NULL,
    comment    VARCHAR(300),
    created_at DATETIME NOT NULL,
    CONSTRAINT chk_ratings_score CHECK (score BETWEEN 1 AND 5),
    CONSTRAINT uk_ratings_user_menu_meal UNIQUE (user_id, menu_id, meal_id),
    CONSTRAINT fk_ratings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ratings_meal FOREIGN KEY (meal_id) REFERENCES meals (id),
    CONSTRAINT fk_ratings_menu FOREIGN KEY (menu_id) REFERENCES menus (id),
    INDEX idx_ratings_meal_id (meal_id),
    INDEX idx_ratings_menu_id (menu_id)
);

CREATE TABLE IF NOT EXISTS catalog_items (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    name     VARCHAR(120) NOT NULL,
    category ENUM('SOUP', 'MAIN', 'SIDE', 'DESSERT') NOT NULL,
    calories INT,
    CONSTRAINT uk_catalog_items_name UNIQUE (name)
);
