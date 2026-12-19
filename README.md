# MealScore

University Cafeteria Menu & Meal Rating System: a full-stack web application with an HTML/CSS/JavaScript
frontend, a Java Spring Boot REST API and a MySQL 8 database.

**GitHub repository:** https://github.com/birseymert-dot/web-project

| Member | Student ID | Role |
|---|---|---|
| Kutay Mert Birşey | 240408801 | Backend & Database |
| Bilal Bazman | 220408027 | Frontend & Admin Panel |

## Setup and run

### 1. Requirements
- **Java 17** (JDK): check with `java -version`
- **Maven 3.9+**: check with `mvn -v`
- **MySQL 8** server running on `localhost:3306` (MySQL Workbench is optional).
  No MySQL? See [Run without MySQL](#run-without-mysql-h2).

### 2. Get the code
```powershell
git clone https://github.com/birseymert-dot/web-project.git
cd web-project
```

### 3. Build
```powershell
mvn -DskipTests package
```
This creates `target/mealscore-1.0.0.jar` (the `target/` folder is generated and not part of the repository).

### 4. Run with MySQL
Give the application your MySQL user and password, then start it. The `mealscore` database, its tables and
the demo data are created automatically on the first start; nothing has to be created by hand.

Windows (PowerShell):
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-mysql-password"
java -jar target/mealscore-1.0.0.jar
```
macOS / Linux:
```bash
DB_USERNAME=root DB_PASSWORD=your-mysql-password java -jar target/mealscore-1.0.0.jar
```
Optional settings: `DB_HOST` (default `localhost`), `DB_PORT` (default `3306`), `DB_NAME` (default `mealscore`),
`PORT` (web port, default `8080`).

### 5. Open the app
When the console shows `Started MealScoreApplication`, open **http://localhost:8080**.
Log in with a demo account (see [Demo data](#demo-data-created-on-first-start)), e.g. the admin
`admin@mealscore.edu.tr` / `Admin12345` to open the Admin Panel. Stop the server with `Ctrl+C`.

### Run without MySQL (H2)
For a quick try without installing MySQL, use the in-memory H2 database (MySQL compatibility mode).
Everything works the same, but the data is reset on every start:
```powershell
java -jar target/mealscore-1.0.0.jar --spring.profiles.active=h2
```

### Troubleshooting
- `Access denied for user 'root'`: `DB_PASSWORD` is wrong or was not set in this terminal.
- `Port 8080 was already in use`: another copy is running; stop it, or start with `--server.port=8081`.
- Demo dates are calculated on the **first** start. To reload fresh demo data on MySQL, run
  `DROP DATABASE mealscore;` and start the application again.
- `mvn spring-boot:run` can fail when the project path contains non-ASCII characters (e.g. `Masaüstü`);
  use `java -jar` as shown above.

### More
- API: http://localhost:8080/api/...
- Swagger UI (API documentation & testing): http://localhost:8080/swagger-ui.html
- Tests: `mvn test` (14 integration tests)
- Postman: import `postman/MealScore.postman_collection.json` and run the whole collection in order
  (38 requests with tests: guest → student → admin). From the command line: `npx newman run postman/MealScore.postman_collection.json`

### Demo data (created on first start)
| Account | E-mail | Password |
|---|---|---|
| Admin | admin@mealscore.edu.tr | Admin12345 |
| Students (8) | ayse.yilmaz@ogr.mealscore.edu.tr, mehmet.kaya@…, zeynep.arslan@…, ahmet.demir@…, elif.sahin@…, can.ozturk@…, deniz.aydin@…, selin.koc@… | Student123 |

Initial data is loaded on start:
- `src/main/resources/schema.sql`: the 6 tables with PK/FK/UNIQUE/CHECK constraints and indexes
- `src/main/resources/data.sql`: 1 admin, 8 students, 30 meals (with photos), **two weeks of menus**
  (last week and this week, Monday–Friday) and sample ratings for the days already served.
  Dates are calculated from `CURRENT_DATE`, and each insert runs only while its table is empty,
  so restarting never duplicates data. The SQL works on both MySQL 8 and H2.
- `turkish-meals.json` → `catalog_items` (130 dishes), loaded by `CatalogLoader` on the first start.

The cafeteria serves Monday–Friday, so on weekends the home page shows "closed today".

All meal photos come from one source, [TheMealDB](https://www.themealdb.com), the same external API the admin
panel uses for "External Meal Search", so they share one style. The 30 demo meals were chosen from the Turkish
catalog so that each one has a matching dish photo on TheMealDB (e.g. Mercimek Çorbası = "Corba",
Zeytinyağlı Taze Fasulye = "Fasoliyyeh Bi Z-Zayt"). If a photo cannot be loaded, the page shows a category icon instead.

When the admin adds a meal and the Turkish catalog has no match, TheMealDB is searched automatically and the
chosen result is saved into our own `meals` table.

## Project structure
```
src/main/java/com/mealscore
├── config/        SecurityConfig, AppConfig (clock), CatalogLoader
├── controller/    REST controllers (admin/ = ADMIN-only endpoints)
├── dto/           JSON request/response records
├── entity/        JPA entities: User, Meal, Menu, Rating, CatalogItem
├── exception/     ApiException + GlobalExceptionHandler (JSON errors)
├── repository/    Spring Data JPA repositories, aggregate queries (AVG/COUNT)
├── security/      UserDetails, JSON 401/403 handlers
├── service/       business rules
└── util/          Turkish-insensitive search helpers
src/main/resources/static/   ← frontend (HTML/CSS/JS) goes here
```

## Frontend

Plain HTML5 + CSS3 + vanilla JavaScript (ES modules, `fetch`), served by Spring Boot from
`src/main/resources/static/`. Open http://localhost:8080 after starting the backend.

| Page | File | Access |
|---|---|---|
| Today's menu | `index.html` | everyone |
| Weekly menu (prev/next week) | `weekly.html` | everyone |
| Meal detail + rate & comment | `meal.html?id=&menuId=` | everyone (form for logged-in users) |
| Top / worst meals | `top.html` | everyone |
| Search & filter (name, category, allergen-free) | `search.html` | everyone |
| Login / Register | `login.html`, `register.html` | guests |
| My ratings (inline edit / delete) | `my-ratings.html` | USER |
| All ratings of every student (filter, delete comment / delete rating) | `admin/ratings.html` | ADMIN |
| Admin: meals (catalog autocomplete, TheMealDB), menus, comments, statistics (Chart.js) | `admin/*.html` | ADMIN |

JavaScript: `js/api.js` (fetch wrapper + auth), `js/ui.js` (components: meal card, read-only stars,
star-rating input, day score badge, distribution bars, toast, autocomplete), `js/layout.js` (navbar,
dark mode, admin sidebar), `js/pages/*.js` and `js/admin/*.js` (one script per page).
All user text is escaped before it is put into HTML (XSS protection). The dark mode choice is saved in `localStorage`.

**Developing the frontend without rebuilding:** run the jar with
`--spring.web.resources.static-locations=file:src/main/resources/static/` and just refresh the browser after editing.
VS Code Live Server (port 5500) also works – the API calls then go to `localhost:8080` automatically.

## Authentication
Session-based (cookie `JSESSIONID`). The frontend must send cookies:
`fetch(url, { credentials: 'include' })` (needed only when the page is served from another port, e.g. Live Server :5500).

- Guests: read menus, meals, ratings
- USER: rate / comment, edit & delete own ratings
- Registration needs a university e-mail: `app.auth.allowed-email-domain=edu.tr` accepts any address ending
  with `.edu.tr`. Put your own university's domain there, or leave it empty to allow any e-mail.
- ADMIN: `/api/admin/**` and `/admin/*.html` (unauthenticated HTML requests are redirected to `/login.html?redirect=…`)

## API

All errors have the same JSON shape:
```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Score must be between 1 and 5",
  "path": "/api/meals/3/ratings", "fieldErrors": { "score": "Score must be between 1 and 5" } }
```

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | guest | `{name, email, password}` → 201 user (logs in automatically); university e-mail only |
| POST | `/api/auth/login` | guest | `{email, password}` → user |
| POST | `/api/auth/logout` | any | ends session |
| GET | `/api/auth/me` | user | current user + role (401 if not logged in) |
| GET | `/api/menus/today` | all | today's menu with dish scores and day score |
| GET | `/api/menus?weekStart=YYYY-MM-DD` | all | Mon–Fri menu (any day of the week accepted; default this week) |
| GET | `/api/menus/{date}` | all | menu of one date |
| GET | `/api/meals?search=&category=&excludeAllergens=GLUTEN,NUTS` | all | search / filter active meals |
| GET | `/api/meals/{id}` | all | detail, average, distribution, servings |
| GET | `/api/meals/top?limit=10`, `/api/meals/worst?limit=10` | all | rankings (min. 3 ratings) |
| GET | `/api/meals/{id}/ratings` | all | comments/ratings, newest first |
| POST | `/api/meals/{id}/ratings` | user | `{score, comment?, menuId? \| menuDate?}` (default: today's menu) |
| PUT | `/api/ratings/{id}` | owner | `{score, comment?}` |
| DELETE | `/api/ratings/{id}` | owner / admin | returns updated scores |
| GET | `/api/users/me/ratings` | user | my ratings |
| GET/POST | `/api/admin/meals` | admin | list all (incl. inactive) / create |
| GET/PUT/DELETE | `/api/admin/meals/{id}` | admin | delete → `DELETED`, or `DEACTIVATED` if it has ratings |
| GET/POST | `/api/admin/menus?from=&to=` | admin | list / create `{menuDate, mealIds:[...]}` |
| GET/PUT/DELETE | `/api/admin/menus/{id}` | admin | menus with ratings cannot be deleted |
| GET | `/api/admin/catalog/search?q=merc&limit=10` | admin | catalog autocomplete |
| GET | `/api/admin/ratings?limit=500` | admin | all ratings of all users (with author), newest first |
| GET | `/api/admin/comments?limit=50` | admin | latest comments |
| DELETE | `/api/admin/comments/{ratingId}` | admin | removes comment text (score stays) |
| GET | `/api/admin/external-meals?q=lentil` | admin | TheMealDB search (502 if unreachable) |
| GET | `/api/admin/stats?weeks=8` | admin | totals, weekly averages, per category, top/worst 5 |

### Example: `GET /api/menus/today`
```json
{
  "menuId": 14, "date": "2026-12-06", "dayOfWeek": "SUNDAY", "ratable": true,
  "dishes": [
    { "mealId": 7, "name": "Mantar Çorbası", "category": "SOUP", "calories": 160, "imageUrl": null,
      "allergens": ["GLUTEN", "LACTOSE"], "score": { "average": 4.83, "count": 6 },
      "myRating": { "id": 120, "score": 5, "comment": "Harika" } }
  ],
  "dayScore": { "average": 4.07, "count": 14 }
}
```
`myRating` is `null` for guests or when the user has not rated that dish on that day.
When there is no menu: `menuId: null, dishes: []`.

### Example: `POST /api/meals/7/ratings` → 201
```json
{
  "rating": { "id": 260, "mealId": 7, "mealName": "Mantar Çorbası", "mealCategory": "SOUP", "menuId": 14,
              "menuDate": "2026-12-06", "score": 5, "comment": "Harika!", "authorName": "Ayşe Y.",
              "createdAt": "2026-12-06T13:05:00", "mine": true },
  "mealId": 7, "menuId": 14, "menuDate": "2026-12-06",
  "dishScore": { "average": 4.86, "count": 7 },
  "dayScore":  { "average": 4.13, "count": 15 },
  "mealScore": { "average": 4.4,  "count": 25 }
}
```
Use `dishScore` / `dayScore` to update the page without reloading.

## Business rules
- One rating per user per dish per day — `UNIQUE(user_id, menu_id, meal_id)` → 409
- Score 1–5 — Bean Validation + `CHECK (score BETWEEN 1 AND 5)`
- Only dishes on a menu dated today or earlier can be rated → 400
- Admins cannot rate or comment (they only moderate) → 403
- One menu per day — `UNIQUE(menu_date)` → 409
- Meals with ratings are deactivated (`is_active=false`), not deleted; menus with ratings cannot be deleted
- Dish score = AVG of ratings of that dish on that menu; day score = AVG of all ratings of that menu
