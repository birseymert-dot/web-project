package com.mealscore.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mealscore.entity.*;
import com.mealscore.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.mealscore.entity.Allergen.*;

/**
 * Fills the database on the first start:
 * 1. the Turkish meal catalog from turkish-meals.json -> catalog_items (if the table is empty)
 * 2. demo data (if there are no users): 1 admin, 8 students, 30 meals, menus for 3 weeks
 *    (last week, this week, next week) and sample ratings for the days that already passed.
 * Dates are calculated from today, so the demo always shows a current menu.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    public static final String ADMIN_EMAIL = "admin@mealscore.edu.tr";
    public static final String ADMIN_PASSWORD = "Admin12345";
    public static final String STUDENT_PASSWORD = "Student123";

    private final CatalogItemRepository catalogRepository;
    private final UserRepository userRepository;
    private final MealRepository mealRepository;
    private final MenuRepository menuRepository;
    private final RatingRepository ratingRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public DataSeeder(CatalogItemRepository catalogRepository, UserRepository userRepository,
                      MealRepository mealRepository, MenuRepository menuRepository,
                      RatingRepository ratingRepository, PasswordEncoder passwordEncoder,
                      ObjectMapper objectMapper, Clock clock) {
        this.catalogRepository = catalogRepository;
        this.userRepository = userRepository;
        this.mealRepository = mealRepository;
        this.menuRepository = menuRepository;
        this.ratingRepository = ratingRepository;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (catalogRepository.count() == 0) {
            seedCatalog();
        }
        if (userRepository.count() == 0) {
            seedDemoData();
        }
    }

    // ------------------------------------------------------------------ catalog

    record CatalogSeed(String name, MealCategory category, Integer calories) {
    }

    private void seedCatalog() throws IOException {
        try (InputStream in = new ClassPathResource("turkish-meals.json").getInputStream()) {
            List<CatalogSeed> seeds = objectMapper.readValue(in, new TypeReference<>() {
            });
            catalogRepository.saveAll(seeds.stream()
                    .map(s -> new CatalogItem(s.name(), s.category(), s.calories()))
                    .toList());
            log.info("Loaded {} Turkish catalog items", seeds.size());
        }
    }

    // ------------------------------------------------------------------ demo data

    private record MealSeed(String name, Set<Allergen> allergens, String description) {
    }

    private static final List<MealSeed> MEALS = List.of(
            // soups
            new MealSeed("Mercimek Çorbası", Set.of(), "Kırmızı mercimek, soğan ve havuçla hazırlanan klasik çorba. Limonla servis edilir."),
            new MealSeed("Ezogelin Çorbası", Set.of(GLUTEN), "Kırmızı mercimek, bulgur ve pirinçle hazırlanan, nane ve pul biberli çorba."),
            new MealSeed("Yayla Çorbası", Set.of(LACTOSE), "Yoğurt, pirinç ve naneyle hazırlanan hafif ve ekşimsi çorba."),
            new MealSeed("Tarhana Çorbası", Set.of(GLUTEN, LACTOSE), "Ev yapımı tarhanadan hazırlanan geleneksel çorba."),
            new MealSeed("Domates Çorbası", Set.of(LACTOSE), "Taze domates ve az miktarda süt ile hazırlanır, üzerine kaşar rendesi eklenir."),
            new MealSeed("Şehriye Çorbası", Set.of(GLUTEN), "Tavuk suyunda arpa şehriye ile hazırlanan çorba."),
            new MealSeed("Mantar Çorbası", Set.of(LACTOSE, GLUTEN), "Kültür mantarı ve krema ile hazırlanan kremalı çorba."),
            // main dishes
            new MealSeed("Tavuk Sote", Set.of(), "Tavuk göğsü, biber, domates ve soğanla sotelenerek hazırlanır."),
            new MealSeed("Kuru Fasulye", Set.of(), "Kuru fasulye, salça ve soğanla pişirilen geleneksel yemek."),
            new MealSeed("Karnıyarık", Set.of(), "Kızartılmış patlıcan içine kıymalı harç konularak fırında pişirilir."),
            new MealSeed("İzmir Köfte", Set.of(GLUTEN), "Fırında patates, biber ve domates soslu köfte."),
            new MealSeed("Fırın Tavuk", Set.of(), "Baharatlarla marine edilmiş tavuk but, fırında patatesle pişirilir."),
            new MealSeed("Etli Nohut", Set.of(), "Kuşbaşı et ve nohutla hazırlanan sulu yemek."),
            new MealSeed("Patlıcan Musakka", Set.of(), "Patlıcan ve kıymanın domates sosuyla fırında pişirilmesiyle hazırlanır."),
            new MealSeed("Mantı", Set.of(GLUTEN, LACTOSE), "Kıymalı mantı, sarımsaklı yoğurt ve tereyağlı sos ile."),
            new MealSeed("Tas Kebabı", Set.of(), "Kuşbaşı dana eti, sebzelerle birlikte kendi suyunda pişirilir."),
            // side dishes
            new MealSeed("Pirinç Pilavı", Set.of(LACTOSE), "Tereyağlı tane tane pirinç pilavı."),
            new MealSeed("Bulgur Pilavı", Set.of(GLUTEN), "Domates ve biberli bulgur pilavı."),
            new MealSeed("Makarna", Set.of(GLUTEN), "Domates soslu makarna."),
            new MealSeed("Cacık", Set.of(LACTOSE), "Yoğurt, salatalık, sarımsak ve naneyle hazırlanan soğuk meze."),
            new MealSeed("Mevsim Salata", Set.of(), "Marul, roka, domates, salatalık ve havuçla hazırlanan salata."),
            new MealSeed("Piyaz", Set.of(), "Kuru fasulye, soğan, maydanoz ve zeytinyağı ile hazırlanan salata."),
            new MealSeed("Fırın Patates", Set.of(), "Baharatlı elma dilim fırın patates."),
            // desserts
            new MealSeed("Kazandibi", Set.of(LACTOSE), "Altı karamelize edilmiş geleneksel sütlü tatlı."),
            new MealSeed("Sütlaç", Set.of(LACTOSE), "Pirinç ve sütle hazırlanan, tarçınla servis edilen tatlı."),
            new MealSeed("Revani", Set.of(GLUTEN, LACTOSE), "İrmikli, şerbetli kek tatlısı."),
            new MealSeed("Şekerpare", Set.of(GLUTEN, LACTOSE, NUTS), "Fındık süslemeli, şerbetli kurabiye tatlısı."),
            new MealSeed("Baklava", Set.of(GLUTEN, LACTOSE, NUTS), "İnce yufka katları arasında ceviz ile hazırlanan şerbetli tatlı."),
            new MealSeed("Mevsim Meyvesi", Set.of(), "Günün taze mevsim meyvesi."),
            new MealSeed("Keşkül", Set.of(LACTOSE, NUTS), "Bademli, sütlü ve hindistan cevizli tatlı.")
    );

    private static final List<String[]> STUDENTS = List.of(
            new String[]{"Ayşe Yılmaz", "ayse.yilmaz"},
            new String[]{"Mehmet Kaya", "mehmet.kaya"},
            new String[]{"Zeynep Arslan", "zeynep.arslan"},
            new String[]{"Ahmet Demir", "ahmet.demir"},
            new String[]{"Elif Şahin", "elif.sahin"},
            new String[]{"Can Öztürk", "can.ozturk"},
            new String[]{"Deniz Aydın", "deniz.aydin"},
            new String[]{"Selin Koç", "selin.koc"});

    private static final List<String> GOOD_COMMENTS = List.of(
            "Çok lezzetliydi, ellerinize sağlık!", "Porsiyon doyurucuydu.", "Bugünün en iyisi buydu.",
            "Sıcak ve taze geldi, harika.", "Tam kıvamındaydı.", "Yine olsa yine yerim.");
    private static final List<String> OK_COMMENTS = List.of(
            "Fena değildi ama biraz tuzsuzdu.", "Ortalama bir lezzet.", "Porsiyon biraz küçüktü.",
            "Daha sıcak servis edilebilirdi.");
    private static final List<String> BAD_COMMENTS = List.of(
            "Bugün biraz fazla tuzluydu.", "Soğuk geldi, beğenmedim.", "Tam pişmemiş gibiydi.",
            "Yağı çok fazlaydı.");

    private void seedDemoData() {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        Random random = new Random(2026);

        // users
        userRepository.save(new User("MealScore Admin", ADMIN_EMAIL, passwordEncoder.encode(ADMIN_PASSWORD),
                Role.ADMIN, now.minusDays(30)));
        String studentHash = passwordEncoder.encode(STUDENT_PASSWORD);
        List<User> students = new ArrayList<>();
        for (String[] s : STUDENTS) {
            students.add(userRepository.save(new User(s[0], s[1] + "@ogr.mealscore.edu.tr", studentHash,
                    Role.USER, now.minusDays(25))));
        }

        // meals (category and calories come from the catalog)
        Map<String, CatalogItem> catalog = catalogRepository.findAll().stream()
                .collect(Collectors.toMap(CatalogItem::getName, Function.identity()));
        Map<MealCategory, List<Meal>> byCategory = new EnumMap<>(MealCategory.class);
        Map<Long, Double> quality = new HashMap<>();
        for (MealSeed seed : MEALS) {
            CatalogItem item = catalog.get(seed.name());
            if (item == null) {
                throw new IllegalStateException("Seed meal is missing from turkish-meals.json: " + seed.name());
            }
            Meal meal = mealRepository.save(new Meal(item.getName(), item.getCategory(), item.getCalories(),
                    null, seed.description(), seed.allergens()));
            byCategory.computeIfAbsent(meal.getCategory(), k -> new ArrayList<>()).add(meal);
            quality.put(meal.getId(), 2.6 + random.nextDouble() * 2.2);   // "true" taste of the meal
        }

        // menus: every day from Monday of last week to Sunday of next week (one soup, main, side, dessert)
        LocalDate first = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
        LocalDate last = first.plusWeeks(3).minusDays(1);
        List<Menu> menus = new ArrayList<>();
        int i = 0;
        for (LocalDate date = first; !date.isAfter(last); date = date.plusDays(1), i++) {
            Menu menu = new Menu(date);
            menu.getMeals().add(pick(byCategory, MealCategory.SOUP, i));
            menu.getMeals().add(pick(byCategory, MealCategory.MAIN, i * 2 + 1));
            menu.getMeals().add(pick(byCategory, MealCategory.SIDE, i + 3));
            menu.getMeals().add(pick(byCategory, MealCategory.DESSERT, i * 3 + 2));
            menus.add(menuRepository.save(menu));
        }

        // ratings for days that already passed (and today)
        List<Rating> ratings = new ArrayList<>();
        for (Menu menu : menus) {
            if (menu.getMenuDate().isAfter(today)) {
                continue;
            }
            for (User student : students) {
                for (Meal meal : menu.getMeals()) {
                    if (random.nextDouble() > 0.6) {
                        continue;
                    }
                    int score = (int) Math.round(quality.get(meal.getId()) + random.nextGaussian() * 0.8);
                    score = Math.max(1, Math.min(5, score));
                    String comment = random.nextDouble() < 0.35 ? randomComment(score, random) : null;
                    LocalDateTime createdAt = menu.getMenuDate().atTime(12, 0).plusMinutes(random.nextInt(150));
                    if (createdAt.isAfter(now)) {
                        createdAt = now.minusMinutes(random.nextInt(30));
                    }
                    ratings.add(new Rating(student, meal, menu, score, comment, createdAt));
                }
            }
        }
        ratingRepository.saveAll(ratings);
        log.info("Demo data created: {} users, {} meals, {} menus, {} ratings. Admin login: {}",
                students.size() + 1, MEALS.size(), menus.size(), ratings.size(), ADMIN_EMAIL);
    }

    private static Meal pick(Map<MealCategory, List<Meal>> byCategory, MealCategory category, int index) {
        List<Meal> list = byCategory.get(category);
        return list.get(Math.floorMod(index, list.size()));
    }

    private static String randomComment(int score, Random random) {
        List<String> pool = score >= 4 ? GOOD_COMMENTS : score == 3 ? OK_COMMENTS : BAD_COMMENTS;
        return pool.get(random.nextInt(pool.size()));
    }
}
