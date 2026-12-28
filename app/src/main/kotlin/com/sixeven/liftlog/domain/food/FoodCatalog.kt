package com.sixeven.liftlog.domain.food

import com.sixeven.liftlog.domain.food.FoodTag.CALORIE_DENSE
import com.sixeven.liftlog.domain.food.FoodTag.FILLING
import com.sixeven.liftlog.domain.food.FoodTag.HIGH_PROTEIN

/**
 * Common Filipino and everyday foods that work offline. Values are typical
 * per-serving estimates (home-style recipes vary), rounded for readability.
 */
object FoodCatalog {
    val foods: List<FoodItem> = listOf(
        // Rice, bread and other staples
        food("rice", "White rice", "1 cup cooked (160 g)", 205, 4.3, 45, 0.4),
        food("brown_rice", "Brown rice", "1 cup cooked (195 g)", 216, 5, 45, 1.8, FILLING),
        food("sinangag", "Garlic fried rice (sinangag)", "1 cup", 290, 5, 48, 8, CALORIE_DENSE),
        food("pandesal", "Pandesal", "1 piece (35 g)", 100, 3, 18, 1.5),
        food("loaf_bread", "Loaf bread", "1 slice", 70, 2.5, 13, 1),
        food("oatmeal", "Oatmeal", "1 cup cooked", 160, 6, 27, 3, FILLING),
        food("kamote", "Sweet potato (kamote), boiled", "1 medium (130 g)", 115, 2, 27, 0.1, FILLING),
        food("corn", "Corn on the cob", "1 ear", 90, 3.3, 19, 1.4, FILLING),
        food("lugaw", "Lugaw", "1 bowl", 150, 3, 32, 1, FILLING),
        food("arroz_caldo", "Arroz caldo", "1 bowl", 280, 14, 40, 7),
        food("champorado", "Champorado", "1 bowl", 320, 6, 60, 7, CALORIE_DENSE),
        food("instant_noodles", "Instant noodles", "1 pack", 380, 8, 52, 15, CALORIE_DENSE),
        food("crackers", "Crackers (SkyFlakes-style)", "1 pack (25 g)", 110, 2.5, 17, 3.5),

        // Eggs, meat and fish
        food("egg_boiled", "Boiled egg", "1 large", 78, 6.3, 0.6, 5.3, HIGH_PROTEIN),
        food("egg_fried", "Fried egg", "1 large", 90, 6.3, 0.4, 7),
        food("chicken_breast", "Chicken breast, grilled", "100 g", 165, 31, 0, 3.6, HIGH_PROTEIN, FILLING),
        food("chicken_adobo", "Chicken adobo", "1 piece with sauce (150 g)", 300, 25, 3, 20, HIGH_PROTEIN),
        food("pork_adobo", "Pork adobo", "1 cup (150 g)", 420, 26, 3, 34, CALORIE_DENSE),
        food("chicken_inasal", "Chicken inasal", "1 leg quarter", 350, 35, 3, 22, HIGH_PROTEIN),
        food("fried_chicken", "Fried chicken", "1 thigh", 280, 20, 8, 18),
        food("tinola", "Tinolang manok", "1 bowl", 230, 25, 9, 10, HIGH_PROTEIN, FILLING),
        food("sinigang", "Sinigang na baboy", "1 bowl", 260, 18, 10, 16, FILLING),
        food("bangus", "Bangus (milkfish), grilled", "100 g", 190, 26, 0, 9, HIGH_PROTEIN),
        food("tilapia", "Tilapia, fried", "1 medium (100 g)", 200, 24, 2, 11, HIGH_PROTEIN),
        food("tuna_water", "Canned tuna in water", "1/2 cup drained (85 g)", 100, 22, 0, 1, HIGH_PROTEIN, FILLING),
        food("sardines", "Sardines in tomato sauce", "1 can (155 g)", 250, 26, 4, 14, HIGH_PROTEIN),
        food("tokwa", "Tofu (tokwa)", "100 g", 145, 15, 3, 9, HIGH_PROTEIN),
        food("tocino", "Tocino", "3 slices (75 g)", 230, 12, 18, 12),
        food("longganisa", "Longganisa", "2 pieces (80 g)", 290, 12, 8, 23, CALORIE_DENSE),
        food("tapa", "Beef tapa", "100 g", 250, 24, 8, 13, HIGH_PROTEIN),
        food("corned_beef", "Corned beef", "1/2 can (130 g)", 280, 22, 2, 20),
        food("hotdog", "Hotdog", "1 piece", 150, 5, 3, 13),
        food("giniling", "Giniling (ground pork)", "1 cup", 300, 20, 12, 19),
        food("menudo", "Menudo", "1 cup", 330, 20, 14, 21),
        food("kare_kare", "Kare-kare", "1 cup", 450, 25, 12, 34, CALORIE_DENSE),
        food("sisig", "Pork sisig", "1 cup", 480, 25, 5, 40, CALORIE_DENSE),
        food("lechon_kawali", "Lechon kawali", "100 g", 500, 20, 0, 46, CALORIE_DENSE),
        food("lumpia", "Lumpiang shanghai", "4 pieces", 260, 10, 16, 17),

        // Vegetables and beans
        food("monggo", "Ginisang monggo", "1 cup", 230, 13, 30, 6, FILLING),
        food("pinakbet", "Pinakbet", "1 cup", 150, 6, 14, 8, FILLING),
        food("chopsuey", "Chopsuey", "1 cup", 130, 8, 12, 6, FILLING),
        food("ampalaya_egg", "Ampalaya with egg", "1 cup", 150, 9, 8, 9, FILLING),

        // Noodles and street food
        food("pancit_canton", "Pancit canton", "1 cup", 330, 10, 45, 12),
        food("pancit_bihon", "Pancit bihon", "1 cup", 230, 10, 35, 6),
        food("spaghetti", "Filipino-style spaghetti", "1 cup", 320, 12, 45, 10),
        food("siopao", "Siopao asado", "1 piece", 290, 11, 45, 7),
        food("fishball", "Fishball with sauce", "10 pieces", 200, 6, 24, 9),

        // Fruit
        food("banana_lakatan", "Banana (lakatan)", "1 medium", 105, 1.3, 27, 0.4, FILLING),
        food("saba", "Saba banana, boiled", "1 piece", 110, 1, 28, 0.3, FILLING),
        food("mango", "Mango", "1 medium", 135, 1, 35, 0.6),
        food("apple", "Apple", "1 medium", 95, 0.5, 25, 0.3, FILLING),
        food("avocado", "Avocado", "1/2 fruit", 160, 2, 9, 15, CALORIE_DENSE),

        // Dairy, protein and nuts
        food("milk", "Fresh milk", "1 cup (240 ml)", 150, 8, 12, 8, CALORIE_DENSE),
        food("milk_lowfat", "Low-fat milk", "1 cup (240 ml)", 105, 8, 12, 2.5, HIGH_PROTEIN),
        food("greek_yogurt", "Greek yogurt, plain non-fat", "1 cup (170 g)", 100, 17, 6, 0, HIGH_PROTEIN, FILLING),
        food("whey", "Whey protein", "1 scoop (30 g)", 120, 24, 3, 1.5, HIGH_PROTEIN),
        food("peanut_butter", "Peanut butter", "2 tbsp (32 g)", 190, 8, 6, 16, CALORIE_DENSE),
        food("peanuts", "Roasted peanuts", "1/4 cup (35 g)", 210, 9, 6, 18, CALORIE_DENSE),
        food("cheese", "Cheese", "1 slice (20 g)", 70, 4, 1, 6),
        food("taho", "Taho", "1 cup", 200, 7, 38, 2),

        // Snacks and sweets
        food("turon", "Turon", "1 piece", 240, 2, 40, 9, CALORIE_DENSE),
        food("ensaymada", "Ensaymada", "1 piece", 300, 6, 38, 14, CALORIE_DENSE),
        food("puto", "Puto", "1 piece", 90, 2, 19, 0.5),
        food("bibingka", "Bibingka", "1 piece", 250, 6, 40, 7, CALORIE_DENSE),

        // Drinks
        food("coffee_3in1", "3-in-1 coffee", "1 sachet", 110, 1, 18, 4),
        food("coffee_black", "Black coffee", "1 cup", 5, 0.3, 0, 0),
        food("soft_drink", "Soft drink", "1 can (330 ml)", 140, 0, 35, 0),
        food("beer", "Beer", "1 bottle (330 ml)", 145, 1, 12, 0),
    )

    private val byKey = foods.associateBy { it.key }

    fun find(key: String): FoodItem? = byKey[key]

    /** Matches every word of the query against name and serving, ignoring case. */
    fun search(query: String): List<FoodItem> {
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return foods
        return foods.filter { food ->
            val text = (food.name + " " + food.servingLabel).lowercase()
            words.all { it in text }
        }
    }

    private fun food(
        id: String,
        name: String,
        serving: String,
        kcal: Number,
        protein: Number,
        carbs: Number,
        fat: Number,
        vararg tags: FoodTag
    ) = FoodItem(
        key = "builtin:$id",
        name = name,
        servingLabel = serving,
        kcal = kcal.toDouble(),
        proteinG = protein.toDouble(),
        carbsG = carbs.toDouble(),
        fatG = fat.toDouble(),
        tags = tags.toSet()
    )
}
