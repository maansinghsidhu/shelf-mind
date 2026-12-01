package io.appfactory.shelfmind.domain

import io.appfactory.shelfmind.domain.model.ChefFilter
import io.appfactory.shelfmind.domain.model.PantryItem

data class ChefPlan(
    val title: String,
    val summary: String,
    val prepMinutes: Int,
    val tags: Set<ChefFilter>,
    val usedItemIds: List<Long>,
    val usedItems: List<String>,
    val steps: List<String>,
    val substitutions: List<String>,
)

/**
 * On-device "Rescue Chef": deterministic, zero-network recipe composer that ranks zero-waste
 * recipes prioritizing items expiring within 48h plus practical pantry substitution tips.
 */
object RescueChef {
    private data class Template(
        val title: String,
        val prepMinutes: Int,
        val tags: Set<ChefFilter>,
        val categories: Set<String>,
        val keywords: Set<String>,
        val needs: List<String>,
        val steps: (List<String>) -> List<String>,
    )

    private val substitutions =
        mapOf(
            "butter" to "Swap butter 1:1 with olive or neutral cooking oil.",
            "milk" to "No milk? Use water plus a splash of cream, or any plant milk 1:1.",
            "egg" to "No egg? Use 1/4 cup mashed banana or applesauce in bakes; silken tofu when scrambling.",
            "onion" to "No onion? Use the white part of leeks or 1/4 tsp onion powder per small onion.",
            "garlic" to "No garlic? Use 1/8 tsp garlic powder per clove.",
            "lemon" to "No lemon? Use a splash of apple cider or white vinegar.",
            "rice" to "No rice? Quinoa, couscous, or any small pasta works great.",
            "pasta" to "No pasta? Serve the sauce over rice, toasted bread, or roasted potatoes.",
            "broth" to "No broth? Water plus a pinch of salt and dried herbs does the trick.",
            "soy sauce" to "No soy sauce? Use a pinch of salt with a drop of vinegar or Worcestershire.",
            "cheese" to "No cheese? Nutritional yeast or a spoon of plain yogurt adds richness.",
            "tortilla" to "No tortillas? Fold into pita, flatbread, or between two toasted bread slices.",
        )

    private val templates =
        listOf(
            Template(
                title = "Garden Rescue Frittata",
                prepMinutes = 18,
                tags = setOf(ChefFilter.VEGETARIAN, ChefFilter.ONE_PAN),
                categories = setOf("Eggs", "Dairy", "Produce", "Leftovers"),
                keywords = setOf("egg", "spinach", "milk", "cheese", "mushroom", "pepper", "tomato"),
                needs = listOf("egg", "onion", "butter"),
            ) { u ->
                listOf(
                    "Preheat oven to 190C / 375F and warm a little butter or olive oil in an oven-safe skillet.",
                    "Chop ${u.joinToString(", ")} small and sauté 4-5 minutes until tender.",
                    "Whisk 6 eggs with a splash of milk, salt, and pepper; pour evenly into the skillet.",
                    "Cook 2 minutes on medium, then bake 10-12 minutes until just set. Rest 3 minutes.",
                )
            },
            Template(
                title = "Last-Call High-Heat Stir-Fry",
                prepMinutes = 15,
                tags = setOf(ChefFilter.QUICK, ChefFilter.ONE_PAN),
                categories = setOf("Produce", "Meat", "Seafood", "Grains", "Leftovers"),
                keywords = setOf("chicken", "beef", "shrimp", "broccoli", "carrot", "pepper", "rice", "soy"),
                needs = listOf("garlic", "soy sauce", "rice"),
            ) { u ->
                listOf(
                    "Slice ${u.joinToString(", ")} thin; sear any protein first over high heat and set aside.",
                    "Toss firmer vegetables in for 3 minutes, then softer greens for 2 minutes.",
                    "Return protein with minced garlic, soy sauce, and 2 tbsp water to glaze.",
                    "Serve hot over steamed rice or noodles.",
                )
            },
            Template(
                title = "Soft-Fruit Compote & Toast",
                prepMinutes = 12,
                tags = setOf(ChefFilter.QUICK, ChefFilter.VEGETARIAN, ChefFilter.ONE_PAN),
                categories = setOf("Produce", "Bakery", "Dairy", "Snacks"),
                keywords = setOf("berry", "berries", "apple", "banana", "bread", "sourdough", "yogurt", "oats"),
                needs = listOf("lemon", "butter"),
            ) { u ->
                listOf(
                    "Chop ${u.joinToString(", ")} into bite-sized pieces and add to a small pot with 2 tbsp water.",
                    "Add a squeeze of lemon and honey or sugar to taste; simmer 7-8 minutes until jammy.",
                    "Spoon warm over toasted bread, yogurt, or morning oats.",
                )
            },
            Template(
                title = "Velvety Pantry Rescue Soup",
                prepMinutes = 22,
                tags = setOf(ChefFilter.VEGETARIAN, ChefFilter.ONE_PAN),
                categories = setOf("Dairy", "Canned", "Condiments", "Produce", "Grains"),
                keywords = setOf("tomato", "carrot", "potato", "beans", "chickpeas", "broth", "cream", "coconut"),
                needs = listOf("onion", "broth", "cheese"),
            ) { u ->
                listOf(
                    "Soften diced onion and garlic in oil for 4 minutes in a heavy pot.",
                    "Stir in ${u.joinToString(", ")} and pour broth or water just to cover.",
                    "Simmer 15 minutes until tender, blend or mash coarsely, and finish with yogurt or cheese.",
                )
            },
            Template(
                title = "15-Minute Skillet Pasta Rescue",
                prepMinutes = 15,
                tags = setOf(ChefFilter.QUICK, ChefFilter.VEGETARIAN),
                categories = setOf("Grains", "Produce", "Dairy", "Canned", "Seafood"),
                keywords = setOf("pasta", "spaghetti", "penne", "spinach", "tomato", "garlic", "cheese", "salmon"),
                needs = listOf("pasta", "garlic", "cheese"),
            ) { u ->
                listOf(
                    "Boil pasta in salted water, saving half a cup of starchy cooking water.",
                    "Warm olive oil and garlic in a wide pan, then wilt or sear ${u.joinToString(", ")}.",
                    "Toss drained pasta with the pan ingredients and pasta water until glossy; finish with cheese.",
                )
            },
            Template(
                title = "Crispy Clean-Out Fried Rice",
                prepMinutes = 14,
                tags = setOf(ChefFilter.QUICK, ChefFilter.ONE_PAN),
                categories = setOf("Grains", "Leftovers", "Eggs", "Produce", "Meat", "Frozen"),
                keywords = setOf("rice", "egg", "peas", "carrot", "onion", "chicken", "shrimp", "bacon"),
                needs = listOf("rice", "egg", "soy sauce"),
            ) { u ->
                listOf(
                    "Dice ${u.joinToString(", ")} into small, even pieces for quick high-heat searing.",
                    "Fry aromatics and vegetables 3 minutes, push aside, and scramble eggs in the space.",
                    "Fold in chilled or cooked rice and soy sauce; fry undisturbed 2 minutes for crispy edges.",
                )
            },
            Template(
                title = "Warm Folded Skillet Quesadilla",
                prepMinutes = 10,
                tags = setOf(ChefFilter.QUICK, ChefFilter.ONE_PAN),
                categories = setOf("Bakery", "Dairy", "Meat", "Produce", "Canned"),
                keywords = setOf("tortilla", "cheese", "beans", "chicken", "avocado", "pepper", "tomato", "spinach"),
                needs = listOf("tortilla", "cheese"),
            ) { u ->
                listOf(
                    "Finely chop or shred ${u.joinToString(", ")} so the filling melts together cleanly.",
                    "Scatter cheese and fillings over half a tortilla or bread slice and fold closed.",
                    "Toast in a lightly oiled skillet 2-3 minutes per side until crisp and golden.",
                )
            },
            Template(
                title = "Sheet-Pan Garlic Herb Roast",
                prepMinutes = 25,
                tags = setOf(ChefFilter.ONE_PAN),
                categories = setOf("Meat", "Seafood", "Produce"),
                keywords = setOf("chicken", "salmon", "cod", "pork", "broccoli", "carrot", "potato", "mushroom"),
                needs = listOf("garlic", "lemon"),
            ) { u ->
                listOf(
                    "Heat oven to 210C / 410F and line a sheet pan.",
                    "Toss ${u.joinToString(", ")} with olive oil, salt, pepper, garlic, and dried herbs.",
                    "Roast 18-22 minutes until caramelized on edges; squeeze lemon right before serving.",
                )
            },
            Template(
                title = "Golden Coconut Pantry Curry",
                prepMinutes = 20,
                tags = setOf(ChefFilter.VEGETARIAN, ChefFilter.ONE_PAN),
                categories = setOf("Canned", "Produce", "Grains", "Spices", "Meat"),
                keywords = setOf("coconut", "chickpeas", "lentils", "spinach", "potato", "chicken", "rice", "cumin"),
                needs = listOf("onion", "garlic", "rice"),
            ) { u ->
                listOf(
                    "Warm oil in a deep skillet and toast cumin, paprika, or curry spices 30 seconds.",
                    "Add ${u.joinToString(", ")} with coconut milk or broth and simmer 12-15 minutes.",
                    "Taste for salt and lemon, then ladle over rice or warm flatbread.",
                )
            },
            Template(
                title = "Overnight & Blender Oat Smoothie",
                prepMinutes = 5,
                tags = setOf(ChefFilter.QUICK, ChefFilter.VEGETARIAN),
                categories = setOf("Dairy", "Produce", "Frozen", "Grains", "Beverages"),
                keywords = setOf("milk", "yogurt", "banana", "berry", "berries", "oats", "spinach", "peanut"),
                needs = listOf("milk"),
            ) { u ->
                listOf(
                    "Combine ${u.joinToString(", ")} in a blender with cold milk or water.",
                    "Blend 45 seconds until silky; add a spoon of oats or peanut butter for staying power.",
                    "Pour chilled or pack into a jar for an instant zero-waste breakfast.",
                )
            },
            Template(
                title = "Mediterranean Harvest Grain Bowl",
                prepMinutes = 15,
                tags = setOf(ChefFilter.QUICK, ChefFilter.VEGETARIAN),
                categories = setOf("Grains", "Produce", "Canned", "Dairy"),
                keywords = setOf("quinoa", "rice", "couscous", "chickpeas", "cucumber", "tomato", "lettuce", "lemon"),
                needs = listOf("lemon", "cheese"),
            ) { u ->
                listOf(
                    "Use cooked or quick-simmered grains as a warm or cool base.",
                    "Arrange ${u.joinToString(", ")} on top with crisp greens or roasted veggies.",
                    "Whisk olive oil, lemon juice or vinegar, salt, and pepper; drizzle to finish.",
                )
            },
        )

    private val fallback =
        Template(
            title = "Clean-Out-The-Fridge Hash",
            prepMinutes = 15,
            tags = setOf(ChefFilter.QUICK, ChefFilter.ONE_PAN),
            categories = emptySet(),
            keywords = emptySet(),
            needs = listOf("onion", "butter", "egg"),
        ) { u ->
            listOf(
                "Dice ${u.joinToString(", ")} into even bite-sized cubes.",
                "Crisp everything in a hot skillet with olive oil or butter for 8-10 minutes.",
                "Season generously and top with a fried egg or spoon of yogurt.",
            )
        }

    fun plan(
        items: List<PantryItem>,
        today: Long = FreshnessCalculator.today(),
        windowDays: Int = FreshnessCalculator.URGENT_DAYS,
    ): ChefPlan? = suggestPlans(items, today, windowDays, ChefFilter.ALL).firstOrNull()

    /** Returns up to 3 ranked zero-waste recipes matching urgent ingredients and [filter]. */
    fun suggestPlans(
        items: List<PantryItem>,
        today: Long = FreshnessCalculator.today(),
        windowDays: Int = FreshnessCalculator.URGENT_DAYS,
        filter: ChefFilter = ChefFilter.ALL,
    ): List<ChefPlan> {
        val active = items.filter { it.consumedAt == null }
        if (active.isEmpty()) return emptyList()

        val urgent = FreshnessCalculator.useWithin(active, windowDays, today)
        val pool = urgent.ifEmpty { FreshnessCalculator.fifo(active) }
        val chosen = pool.take(MAX_INGREDIENTS)
        val candidates =
            templates.filter { filter == ChefFilter.ALL || filter in it.tags }.ifEmpty { templates }

        val ranked =
            candidates
                .map { t -> t to scoreTemplate(t, chosen) }
                .filter { (_, score) -> score > 0 }
                .sortedByDescending { (_, score) -> score }
                .map { (t, _) -> buildPlan(t, chosen, active, urgent.isNotEmpty(), windowDays) }
                .take(MAX_PLANS)

        return ranked.ifEmpty {
            listOf(buildPlan(fallback, chosen, active, urgent.isNotEmpty(), windowDays))
        }
    }

    private fun scoreTemplate(template: Template, chosen: List<PantryItem>): Int = chosen.sumOf { item ->
        val lower = item.name.lowercase()
        val kwHits = template.keywords.count { lower.contains(it) } * KEYWORD_WEIGHT
        val catHit = if (item.category in template.categories) CATEGORY_WEIGHT else 0
        kwHits + catHit
    }

    private fun buildPlan(
        template: Template,
        chosen: List<PantryItem>,
        active: List<PantryItem>,
        hasUrgent: Boolean,
        windowDays: Int,
    ): ChefPlan {
        val names = chosen.map { it.name }
        val pantryText = active.joinToString(" ") { it.name.lowercase() }
        val tips = template.needs.filter { need -> !pantryText.contains(need) }.mapNotNull { substitutions[it] }
        val summary =
            if (hasUrgent) {
                "Rescues ${names.size} item(s) expiring within ${windowDays * HOURS_PER_DAY}h"
            } else {
                "Uses your oldest items first in FIFO order"
            }
        return ChefPlan(
            title = template.title,
            summary = summary,
            prepMinutes = template.prepMinutes,
            tags = template.tags,
            usedItemIds = chosen.map { it.id },
            usedItems = names,
            steps = template.steps(names),
            substitutions = tips,
        )
    }

    private const val MAX_INGREDIENTS = 5
    private const val MAX_PLANS = 3
    private const val HOURS_PER_DAY = 24
    private const val KEYWORD_WEIGHT = 3
    private const val CATEGORY_WEIGHT = 1
}
