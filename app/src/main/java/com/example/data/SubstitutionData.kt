package com.example.data

data class Substitution(
    val originalIngredient: String,
    val replacement: String,
    val typicalUse: String,
    val calorieModifier: Int, // Change in calories (e.g. -100)
    val instructionAdjustment: String // How to modify steps
)

object SubstitutionData {
    val list = listOf(
        Substitution("Butter", "Olive Oil", "Baking / Sautéing", 20, "Use liquid olive oil directly instead of melting butter."),
        Substitution("Butter", "Margarine", "Baking / Sautéing / Spreading", -10, "Substitute margarine 1:1 for butter."),
        Substitution("Greek Yogurt", "Sour Cream", "Baking / Sauces / Dips", 50, "Substitute sour cream 1:1. It yields a slightly richer, tangier texture."),
        Substitution("Greek Yogurt", "Coconut Yogurt", "Dairy-Free Substitute", -20, "Use coconut yogurt 1:1 for a delicious dairy-free alternative."),
        Substitution("Chicken Breast", "Tofu", "Vegetarian Substitute", -120, "Use extra-firm tofu (pressed and cubed). Pan-fry or bake for 5 minutes less than chicken."),
        Substitution("Chicken Breast", "Tempeh", "High-Protein Plant Base", -60, "Use sliced tempeh. Sauté with a splash of soy sauce/tamari for depth."),
        Substitution("Pasta", "Zucchini Noodles", "Low-Carb / Gluten-Free", -240, "Sauté zucchini noodles gently for only 1-2 minutes until warm; do not boil."),
        Substitution("Pasta", "Gluten-Free Pasta", "Gluten-Free Alternative", 0, "Boil according to gluten-free package instructions and rinse with warm water."),
        Substitution("Soy Sauce", "Coconut Aminos", "Soy-Free / Paleo", -15, "Substitute coconut aminos 1:1. It provides a slightly sweeter, soy-free flavor."),
        Substitution("Soy Sauce", "Tamari", "Gluten-Free Alternative", 0, "Substitute tamari 1:1 for a rich, gluten-free soy flavor."),
        Substitution("Garlic", "Garlic Powder", "Pantry Alternative", 0, "Use 1/4 teaspoon of garlic powder per clove of garlic required."),
        Substitution("Garlic", "Shallots", "Mild oniony-garlic flavor", 5, "Sauté minced shallots for a delicate, sweet onion-garlic flavor."),
        Substitution("Spinach", "Kale", "Hearty green base", 10, "Sauté kale 3-4 minutes longer than spinach to soften the leaves properly."),
        Substitution("Spinach", "Arugula", "Peppery fresh green", -5, "Use raw arugula as a fresh, peppery topping instead of cooking/wilting it."),
        Substitution("Heavy Cream", "Coconut Milk", "Dairy-Free / Vegan Alternative", -40, "Use full-fat canned coconut milk 1:1 for rich, dairy-free creaminess."),
        Substitution("Heavy Cream", "Milk & Butter", "Rich dairy emulsion", -20, "Whisk 3/4 cup milk with 1/4 cup melted butter to simulate cream in recipes."),
        Substitution("Bacon", "Turkey Bacon", "Lower Fat Alternative", -100, "Cook turkey bacon until crisp. It will brown and crisp up slightly faster."),
        Substitution("Bacon", "Smoked Tofu Strips", "Vegetarian Smoky Alternative", -130, "Pan-fry seasoned smoked tofu strips until crispy on the edges."),
        Substitution("Eggs", "Flax Egg", "Vegan Binder", -10, "Mix 1 tbsp ground flaxseed with 3 tbsp water; let stand 5 minutes to thicken."),
        Substitution("Eggs", "Applesauce", "Moist Baking Binder", -20, "Use 1/4 cup unsweetened applesauce per egg to add moisture to baked recipes."),
        Substitution("Cheddar Cheese", "Nutritional Yeast", "Vegan Cheesy Seasoning", -70, "Sprinkle 2 tablespoons of nutritional yeast for a cheesy, nutty flavor."),
        Substitution("Cheddar Cheese", "Mozzarella", "Mild Melting Alternative", -15, "Substitute mozzarella 1:1. Offers a milder taste and beautiful stretch.")
    )

    fun getSubstitutionsFor(ingredient: String): List<Substitution> {
        return list.filter { sub ->
            ingredient.contains(sub.originalIngredient, ignoreCase = true) ||
            sub.originalIngredient.contains(ingredient, ignoreCase = true)
        }
    }
}
