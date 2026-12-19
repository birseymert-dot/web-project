package com.mealscore;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MealScoreApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    // demo accounts from data.sql
    static final String ADMIN_EMAIL = "admin@mealscore.edu.tr";
    static final String ADMIN_PASSWORD = "Admin12345";
    static final ZoneId ZONE = ZoneId.of("Europe/Istanbul");

    // ---------------------------------------------------------------- helpers

    private MockHttpSession login(String email, String password) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/auth/login").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk());
        return session;
    }

    private MockHttpSession newStudent() throws Exception {
        String email = "s" + UUID.randomUUID().toString().substring(0, 8) + "@ogr.test.edu.tr";
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/auth/register").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Student\",\"email\":\"" + email + "\",\"password\":\"Password1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"));
        return session;
    }

    private MockHttpSession admin() throws Exception {
        return login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    private JsonNode fetch(String url, MockHttpSession session) throws Exception {
        var request = get(url);
        if (session != null) {
            request.session(session);
        }
        MvcResult r = mvc.perform(request).andExpect(status().isOk()).andReturn();
        return json.readTree(r.getResponse().getContentAsByteArray());
    }

    /**
     * data.sql only has Monday-Friday menus, so on weekends (or for future dates) the menu of a date
     * is created through the admin API: one dish of every category.
     */
    private JsonNode ensureMenu(LocalDate date) throws Exception {
        JsonNode day = fetch("/api/menus/" + date, null);
        if (!day.get("menuId").isNull()) {
            return day;
        }
        StringBuilder ids = new StringBuilder();
        for (String category : new String[]{"SOUP", "MAIN", "SIDE", "DESSERT"}) {
            JsonNode meals = fetch("/api/meals?category=" + category, null);
            ids.append(ids.length() == 0 ? "" : ",").append(meals.get(meals.size() - 1).get("id").asLong());
        }
        mvc.perform(post("/api/admin/menus").session(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuDate\":\"" + date + "\",\"mealIds\":[" + ids + "]}"))
                .andExpect(status().isCreated());
        return fetch("/api/menus/" + date, null);
    }

    private LocalDate today() {
        return LocalDate.now(ZONE);
    }

    // ---------------------------------------------------------------- auth

    @Test
    void onlyUniversityEmailsCanRegister() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\"someone@gmail.com\",\"password\":\"Password1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Please use your university e-mail (ending with edu.tr)"));
    }


    @Test
    void registerLogsInAndMeReturnsUser() throws Exception {
        MockHttpSession session = newStudent();
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Student"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void meWithoutLoginIs401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Please log in first"));
    }

    @Test
    void wrongPasswordIs401AndShortPasswordIs400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ADMIN_EMAIL + "\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\"x@test.edu.tr\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void duplicateEmailIs409() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\"ADMIN@mealscore.edu.tr\",\"password\":\"Password1\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void logoutEndsSession() throws Exception {
        MockHttpSession session = newStudent();
        mvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- menus

    @Test
    void todayAndWeeklyMenusHaveScores() throws Exception {
        ensureMenu(today());
        JsonNode today = fetch("/api/menus/today", null);
        assertThat(today.get("menuId").isNull()).isFalse();
        assertThat(today.get("dishes")).hasSize(4);
        assertThat(today.get("dishes").get(0).get("category").asText()).isEqualTo("SOUP");
        assertThat(today.get("ratable").asBoolean()).isTrue();

        JsonNode week = fetch("/api/menus?weekStart=" + today().minusWeeks(1), null);
        assertThat(week.get("days")).hasSize(5);
        assertThat(week.get("weekStart").asText()).isNotBlank();
        // last week has ratings, so every day has a day score
        for (JsonNode day : week.get("days")) {
            assertThat(day.get("dayScore").get("count").asLong()).isPositive();
        }
    }

    // ---------------------------------------------------------------- ratings

    @Test
    void ratingRulesAndInstantScores() throws Exception {
        ensureMenu(today());
        MockHttpSession student = newStudent();
        JsonNode today = fetch("/api/menus/today", student);
        long mealId = today.get("dishes").get(0).get("mealId").asLong();
        long dayCountBefore = today.get("dayScore").get("count").asLong();

        // guest cannot rate
        mvc.perform(post("/api/meals/" + mealId + "/ratings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\":5}")).andExpect(status().isUnauthorized());

        // score out of range
        mvc.perform(post("/api/meals/" + mealId + "/ratings").session(student).contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\":6}")).andExpect(status().isBadRequest());

        // first rating OK, scores returned
        MvcResult created = mvc.perform(post("/api/meals/" + mealId + "/ratings").session(student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":5,\"comment\":\"  Harika!  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating.comment").value("Harika!"))
                .andExpect(jsonPath("$.rating.mine").value(true))
                .andExpect(jsonPath("$.dayScore.count").value(dayCountBefore + 1))
                .andReturn();
        long ratingId = json.readTree(created.getResponse().getContentAsByteArray()).get("rating").get("id").asLong();

        // second rating for the same dish/day -> 409
        mvc.perform(post("/api/meals/" + mealId + "/ratings").session(student).contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\":3}")).andExpect(status().isConflict());

        // today's menu now shows my rating
        JsonNode after = fetch("/api/menus/today", student);
        assertThat(after.get("dishes").get(0).get("myRating").get("score").asInt()).isEqualTo(5);

        // another user cannot edit it
        MockHttpSession other = newStudent();
        mvc.perform(put("/api/ratings/" + ratingId).session(other).contentType(MediaType.APPLICATION_JSON)
                .content("{\"score\":1}")).andExpect(status().isForbidden());

        // owner edits
        mvc.perform(put("/api/ratings/" + ratingId).session(student).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":2,\"comment\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating.score").value(2))
                .andExpect(jsonPath("$.rating.comment").doesNotExist());

        // my ratings
        mvc.perform(get("/api/users/me/ratings").session(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // owner deletes, day score count goes back
        mvc.perform(delete("/api/ratings/" + ratingId).session(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dayScore.count").value(dayCountBefore));
    }

    @Test
    void cannotRateFutureMenuOrMealNotOnMenu() throws Exception {
        MockHttpSession student = newStudent();
        LocalDate tomorrow = today().plusDays(1);
        JsonNode future = ensureMenu(tomorrow);
        long futureMealId = future.get("dishes").get(0).get("mealId").asLong();
        assertThat(future.get("ratable").asBoolean()).isFalse();

        mvc.perform(post("/api/meals/" + futureMealId + "/ratings").session(student)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":4,\"menuDate\":\"" + tomorrow + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("You can only rate meals that have already been served"));

        // a meal that is not on today's menu
        JsonNode today = ensureMenu(today());
        long todayMealId = today.get("dishes").get(0).get("mealId").asLong();
        JsonNode soups = fetch("/api/meals?category=SOUP", null);
        long otherSoup = 0;
        for (JsonNode s : soups) {
            if (s.get("id").asLong() != todayMealId) {
                otherSoup = s.get("id").asLong();
                break;
            }
        }
        mvc.perform(post("/api/meals/" + otherSoup + "/ratings").session(student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"score\":4}"))
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------- meals

    @Test
    void mealDetailSearchAndRankings() throws Exception {
        JsonNode results = fetch("/api/meals?search=corba", null);
        assertThat(results.size()).isGreaterThanOrEqualTo(5);
        assertThat(results.get(0).get("category").asText()).isEqualTo("SOUP");

        JsonNode glutenFree = fetch("/api/meals?excludeAllergens=GLUTEN,LACTOSE", null);
        for (JsonNode m : glutenFree) {
            assertThat(m.get("allergens").toString()).doesNotContain("GLUTEN").doesNotContain("LACTOSE");
        }

        long id = results.get(0).get("id").asLong();
        JsonNode detail = fetch("/api/meals/" + id, null);
        long sum = 0;
        for (int star = 1; star <= 5; star++) {
            sum += detail.get("distribution").get(String.valueOf(star)).asLong();
        }
        assertThat(sum).isEqualTo(detail.get("score").get("count").asLong());

        JsonNode top = fetch("/api/meals/top?limit=5", null);
        JsonNode worst = fetch("/api/meals/worst?limit=5", null);
        assertThat(top.size()).isPositive();
        assertThat(top.get(0).get("score").get("average").asDouble())
                .isGreaterThanOrEqualTo(worst.get(0).get("score").get("average").asDouble());
        assertThat(top.get(0).get("score").get("count").asLong()).isGreaterThanOrEqualTo(3);

        mvc.perform(get("/api/meals/999999")).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- admin

    @Test
    void adminEndpointsAreProtected() throws Exception {
        mvc.perform(get("/api/admin/meals")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/meals").session(newStudent())).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/meals").session(admin())).andExpect(status().isOk());
    }

    @Test
    void catalogAutocomplete() throws Exception {
        JsonNode s = fetch("/api/admin/catalog/search?q=merc", admin());
        assertThat(s.size()).isGreaterThanOrEqualTo(3);
        assertThat(s.get(0).get("name").asText()).startsWith("Mercimek");
        // "CORBA" finds the soups (Turkish letters ignored): 18 in the catalog
        JsonNode c = fetch("/api/admin/catalog/search?q=CORBA&limit=50", admin());
        assertThat(c.size()).isEqualTo(18);
    }

    @Test
    void adminMealAndMenuLifecycle() throws Exception {
        MockHttpSession admin = admin();

        // create meal
        MvcResult r = mvc.perform(post("/api/admin/meals").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test Pilavı\",\"category\":\"side\",\"calories\":200,"
                                + "\"allergens\":[\"GLUTEN\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();
        long mealId = json.readTree(r.getResponse().getContentAsByteArray()).get("id").asLong();

        // create a menu far in the future with the new meal
        String date = "2030-01-07";
        MvcResult m = mvc.perform(post("/api/admin/menus").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuDate\":\"" + date + "\",\"mealIds\":[" + mealId + "]}"))
                .andExpect(status().isCreated())
                .andReturn();
        long menuId = json.readTree(m.getResponse().getContentAsByteArray()).get("id").asLong();

        // one menu per day
        mvc.perform(post("/api/admin/menus").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"menuDate\":\"" + date + "\",\"mealIds\":[" + mealId + "]}"))
                .andExpect(status().isConflict());

        // meal without ratings is really deleted (and removed from the menu)
        mvc.perform(delete("/api/admin/meals/" + mealId).session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("DELETED"));
        mvc.perform(get("/api/admin/menus/" + menuId).session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meals.length()").value(0));
        mvc.perform(delete("/api/admin/menus/" + menuId).session(admin)).andExpect(status().isNoContent());

        // a meal with ratings is deactivated instead
        long ratedMealId = fetch("/api/meals/top?limit=1", null).get(0).get("id").asLong();
        mvc.perform(delete("/api/admin/meals/" + ratedMealId).session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("DEACTIVATED"));
        mvc.perform(get("/api/meals/" + ratedMealId))
                .andExpect(jsonPath("$.active").value(false));
        // reactivate so other tests are not affected
        JsonNode meal = fetch("/api/meals/" + ratedMealId, null);
        mvc.perform(put("/api/admin/meals/" + ratedMealId).session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + meal.get("name").asText() + "\",\"category\":\""
                                + meal.get("category").asText() + "\",\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        // a menu with ratings (last week's Monday, from data.sql) cannot be deleted
        JsonNode lastWeek = fetch("/api/menus?weekStart=" + today().minusWeeks(1), null);
        long ratedMenuId = lastWeek.get("days").get(0).get("menuId").asLong();
        mvc.perform(delete("/api/admin/menus/" + ratedMenuId).session(admin)).andExpect(status().isConflict());
    }

    @Test
    void commentModerationAndStats() throws Exception {
        MockHttpSession admin = admin();
        JsonNode comments = fetch("/api/admin/comments?limit=5", admin);
        assertThat(comments.size()).isPositive();
        long ratingId = comments.get(0).get("id").asLong();

        mvc.perform(delete("/api/admin/comments/" + ratingId).session(admin)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/comments/" + ratingId).session(admin)).andExpect(status().isNotFound());

        JsonNode stats = fetch("/api/admin/stats", admin);
        assertThat(stats.get("totals").get("ratings").asLong()).isPositive();
        assertThat(stats.get("weeklyAverages")).hasSize(8);
        assertThat(stats.get("categories")).hasSize(4);
    }

    @Test
    void adminCannotRateButSeesAndDeletesAllRatings() throws Exception {
        ensureMenu(today());
        MockHttpSession admin = admin();
        long mealId = fetch("/api/menus/today", admin).get("dishes").get(0).get("mealId").asLong();

        // admins moderate, they do not rate
        mvc.perform(post("/api/meals/" + mealId + "/ratings").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":5,\"comment\":\"Admin yorumu\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Admins cannot rate or comment on meals"));

        // "All Ratings" lists every student's rating, with or without a comment; students cannot open it
        mvc.perform(get("/api/admin/ratings").session(newStudent())).andExpect(status().isForbidden());
        JsonNode all = fetch("/api/admin/ratings?limit=1000", admin);
        assertThat(all.size()).isGreaterThan(fetch("/api/admin/comments?limit=200", admin).size());
        assertThat(all.get(0).get("authorEmail").asText()).isNotBlank();

        // the admin can delete any student's whole rating
        long ratingId = all.get(0).get("id").asLong();
        mvc.perform(delete("/api/ratings/" + ratingId).session(admin)).andExpect(status().isOk());
        assertThat(fetch("/api/admin/ratings?limit=1000", admin).size()).isEqualTo(all.size() - 1);
    }
}
