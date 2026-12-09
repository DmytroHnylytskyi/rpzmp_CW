package ua.kpi.receptariy.data

import ua.kpi.receptariy.data.model.CookingStep
import ua.kpi.receptariy.data.model.DietaryTag
import ua.kpi.receptariy.data.model.DifficultyLevel
import ua.kpi.receptariy.data.model.Ingredient
import ua.kpi.receptariy.data.model.IngredientGroup
import ua.kpi.receptariy.data.model.Recipe
import ua.kpi.receptariy.data.model.RecipeCategory
import ua.kpi.receptariy.data.model.ShoppingItem

/** Початковий україномовний каталог перевірених кулінарних рецептів та списку покупок. */
object SeedRecipeCatalog {

    fun initialRecipes(): List<Recipe> = listOf(
        Recipe(
            id = "rec-borsch",
            title = "Український борщ із буряком та капустою",
            subtitle = "Класична перша страва з насиченим буряковим бульйоном",
            description = "Традиційний український борщ зі столовим буряком, картоплею, свіжою капустою, морквою, томатною заправкою та зеленню.",
            category = RecipeCategory.SOUP,
            cuisine = "Українська",
            difficulty = DifficultyLevel.MEDIUM,
            prepTimeMinutes = 25,
            cookTimeMinutes = 60,
            defaultServings = 6,
            caloriesPerServing = 280,
            proteinGrams = 15,
            fatGrams = 10,
            carbsGrams = 32,
            imageUrl = "https://www.themealdb.com/images/media/meals/zadvgb1699012544.jpg",
            videoUrl = "https://www.youtube.com/watch?v=6CXgPVw_-0g",
            sourceName = "TheMealDB",
            sourceUrl = "https://www.themealdb.com/meal/53078",
            isFavorite = true,
            rating = 4.9,
            dietaryTags = setOf(DietaryTag.GLUTEN_FREE, DietaryTag.DAIRY_FREE),
            ingredients = listOf(
                Ingredient("b1", "Яловичина або овочевий бульйон", 600.0, "г", IngredientGroup.MEAT_FISH),
                Ingredient("b2", "Буряк столовий", 300.0, "г", IngredientGroup.PRODUCE),
                Ingredient("b3", "Картопля", 400.0, "г", IngredientGroup.PRODUCE),
                Ingredient("b4", "Капуста білокачанна", 350.0, "г", IngredientGroup.PRODUCE),
                Ingredient("b5", "Морква та цибуля", 200.0, "г", IngredientGroup.PRODUCE),
                Ingredient("b6", "Томатна паста", 45.0, "г", IngredientGroup.SPICES),
                Ingredient("b7", "Часник і кріп свіжий", 30.0, "г", IngredientGroup.PRODUCE)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Підготовка основи бульйону",
                    instruction = "Залийте основу 2,5 л холодної води, доведіть до кипіння, зніміть піну та варіть на слабкому вогні 35 хвилин.",
                    timerSeconds = 2100,
                    tip = "Лавровий лист і духмяний перець додайте за 15 хвилин до готовності бульйону."
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Пасерування бурякової засмажки",
                    instruction = "Натріть буряк і моркву, наріжте цибулю. Обсмажте овочі, додайте томатну пасту та тушкуйте під кришкою 12 хвилин.",
                    timerSeconds = 720,
                    tip = "Чайна ложка лимонного соку зберігає насичений рубіновий колір буряка."
                ),
                CookingStep(
                    stepNumber = 3,
                    title = "Закладання овочів і настоювання",
                    instruction = "Додайте картоплю на 10 хвилин, далі капусту й засмажку. Проваріть 12 хвилин, заправте часником і зеленню.",
                    timerSeconds = 720
                )
            )
        ),
        Recipe(
            id = "rec-pancakes",
            title = "Пишні панкейки з ягодами та медом",
            subtitle = "Швидкий домашній сніданок на сковороді",
            description = "М'які золотисті панкейки на молоці з яйцями та дрібкою розпушувача, подані зі свіжими ягодами й натуральним медом.",
            category = RecipeCategory.BREAKFAST,
            cuisine = "Американська",
            difficulty = DifficultyLevel.EASY,
            prepTimeMinutes = 10,
            cookTimeMinutes = 15,
            defaultServings = 2,
            caloriesPerServing = 360,
            proteinGrams = 11,
            fatGrams = 12,
            carbsGrams = 52,
            imageUrl = "https://www.themealdb.com/images/media/meals/rwuyqx1511383174.jpg",
            videoUrl = "https://www.youtube.com/watch?v=LWuuCndtJr0",
            sourceName = "Allrecipes / TheMealDB",
            sourceUrl = "https://www.bbcgoodfood.com/recipes/2907669/easy-pancakes",
            isFavorite = true,
            rating = 4.8,
            dietaryTags = setOf(DietaryTag.VEGETARIAN, DietaryTag.QUICK_MEAL),
            ingredients = listOf(
                Ingredient("p1", "Борошно пшеничне", 150.0, "г", IngredientGroup.GROCERY),
                Ingredient("p2", "Молоко 2,5%", 200.0, "мл", IngredientGroup.DAIRY),
                Ingredient("p3", "Яйця курячі", 2.0, "шт", IngredientGroup.DAIRY),
                Ingredient("p4", "Масло вершкове розтоплене", 25.0, "г", IngredientGroup.DAIRY),
                Ingredient("p5", "Цукор та розпушувач", 25.0, "г", IngredientGroup.GROCERY),
                Ingredient("p6", "Ягоди свіжі (лохина, малина)", 100.0, "г", IngredientGroup.FRUITS),
                Ingredient("p7", "Мед або кленовий сироп", 30.0, "мл", IngredientGroup.SPICES)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Замішування тіста",
                    instruction = "З'єднайте просіяне борошно, цукор і розпушувач. Окремо збийте яйця з молоком і розтопленим маслом, після чого об'єднайте маси.",
                    timerSeconds = 0
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Випікання на сухій сковороді",
                    instruction = "Виливайте порції тіста на розігріту сковороду. Смажте до появи бульбашок на поверхні, переверніть і готуйте ще 1–2 хвилини.",
                    timerSeconds = 180
                ),
                CookingStep(
                    stepNumber = 3,
                    title = "Подача",
                    instruction = "Викладіть панкейки стопкою, додайте свіжі ягоди та полийте медом.",
                    timerSeconds = 0
                )
            )
        ),
        Recipe(
            id = "rec-carbonara",
            title = "Паста карбонара з гуанчале",
            subtitle = "Автентичний римський рецепт без вершків",
            description = "Спагеті аль денте в шовковистій емульсії з яєчних жовтків, витриманого пекоріно романо, чорного перцю та хрусткої щічки.",
            category = RecipeCategory.PASTA,
            cuisine = "Італійська",
            difficulty = DifficultyLevel.MEDIUM,
            prepTimeMinutes = 10,
            cookTimeMinutes = 15,
            defaultServings = 2,
            caloriesPerServing = 540,
            proteinGrams = 23,
            fatGrams = 24,
            carbsGrams = 56,
            imageUrl = "https://www.themealdb.com/images/media/meals/llcbn01574260722.jpg",
            videoUrl = "https://www.youtube.com/watch?v=_T6jkRvhlkk",
            sourceName = "BBC Good Food / TheMealDB",
            sourceUrl = "https://www.bbcgoodfood.com/recipes/ultimate-spaghetti-carbonara-recipe",
            rating = 4.9,
            dietaryTags = setOf(DietaryTag.QUICK_MEAL),
            ingredients = listOf(
                Ingredient("c1", "Спагеті з твердих сортів", 200.0, "г", IngredientGroup.GROCERY),
                Ingredient("c2", "Гуанчале або панчета", 110.0, "г", IngredientGroup.MEAT_FISH),
                Ingredient("c3", "Жовтки яєчні", 3.0, "шт", IngredientGroup.DAIRY),
                Ingredient("c4", "Сир Пекоріно Романо", 60.0, "г", IngredientGroup.DAIRY),
                Ingredient("c5", "Чорний перець свіжомелений", 4.0, "г", IngredientGroup.SPICES)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Варіння пасти аль денте",
                    instruction = "Опустіть спагеті в підсолений окріп і варіть на 1 хвилину менше за вказаний час. Збережіть 100 мл води з-під пасти.",
                    timerSeconds = 540
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Обсмажування гуанчале",
                    instruction = "Витопіть жир із брусочків гуанчале на середньо-слабкому вогні протягом 5 хвилин до хрусткої скоринки.",
                    timerSeconds = 300
                ),
                CookingStep(
                    stepNumber = 3,
                    title = "Емульгування соусу",
                    instruction = "Зніміть сковороду з плити, перекладіть пасту, додайте жовтки з тертим сиром і перцем, підливаючи крохмальну воду.",
                    timerSeconds = 60,
                    tip = "Не тримайте сковороду на відкритому вогні після додавання жовтків."
                )
            )
        ),
        Recipe(
            id = "rec-salmon-baked",
            title = "Запечений лосось із фенхелем та томатами",
            subtitle = "Ароматна середземноморська основна страва в духовці",
            description = "Ніжне філе лосося, запечене на подушці з тонко нарізаного фенхелю, стиглих томатів, лимонної цедри та оливкової олії.",
            category = RecipeCategory.MAIN_COURSE,
            cuisine = "Середземноморська",
            difficulty = DifficultyLevel.EASY,
            prepTimeMinutes = 10,
            cookTimeMinutes = 20,
            defaultServings = 2,
            caloriesPerServing = 465,
            proteinGrams = 35,
            fatGrams = 26,
            carbsGrams = 18,
            imageUrl = "https://www.themealdb.com/images/media/meals/1548772327.jpg",
            videoUrl = "https://www.youtube.com/watch?v=xvPR2Tfw5k0",
            sourceName = "BBC Good Food / TheMealDB",
            sourceUrl = "https://www.bbcgoodfood.com/recipes/7745/baked-salmon-with-fennel-and-tomatoes",
            rating = 4.8,
            dietaryTags = setOf(DietaryTag.GLUTEN_FREE, DietaryTag.DAIRY_FREE, DietaryTag.HIGH_PROTEIN, DietaryTag.QUICK_MEAL),
            ingredients = listOf(
                Ingredient("l1", "Філе лосося", 340.0, "г", IngredientGroup.MEAT_FISH),
                Ingredient("l2", "Фенхель свіжий", 200.0, "г", IngredientGroup.PRODUCE),
                Ingredient("l3", "Томати стиглі", 250.0, "г", IngredientGroup.PRODUCE),
                Ingredient("l4", "Лимон (сік і цедра)", 1.0, "шт", IngredientGroup.FRUITS),
                Ingredient("l5", "Олія оливкова", 25.0, "мл", IngredientGroup.SPICES),
                Ingredient("l6", "Кріп і чорний перець", 15.0, "г", IngredientGroup.SPICES)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Запікання овочевої подушки",
                    instruction = "Наріжте фенхель тонкими скибками, змішайте з оливковою олією й томатами та запікайте при 200 °C 10 хвилин.",
                    timerSeconds = 600
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Запікання лосося",
                    instruction = "Викладіть філе лосося поверх овочів, збризніть лимонним соком і запікайте ще 12 хвилин до ніжної текстури.",
                    timerSeconds = 720
                )
            )
        ),
        Recipe(
            id = "rec-salmon-salad",
            title = "Салат із лососем, авокадо та огірком",
            subtitle = "Свіжий високобілковий салат із цитрусовою заправкою",
            description = "Поєднання слабосоленого або запеченого лосося, стиглого авокадо, хрусткого огірка, листя салату та оливково-лимонного соусу.",
            category = RecipeCategory.SALAD,
            cuisine = "Європейська",
            difficulty = DifficultyLevel.EASY,
            prepTimeMinutes = 15,
            cookTimeMinutes = 0,
            defaultServings = 2,
            caloriesPerServing = 390,
            proteinGrams = 26,
            fatGrams = 25,
            carbsGrams = 14,
            imageUrl = "https://www.themealdb.com/images/media/meals/1549542994.jpg",
            videoUrl = "https://www.youtube.com/watch?v=FJiu2S0Xap0",
            sourceName = "BBC Good Food / TheMealDB",
            sourceUrl = "https://www.bbcgoodfood.com/recipes/4521/salmon-avocado-and-cucumber-salad",
            rating = 4.7,
            dietaryTags = setOf(DietaryTag.GLUTEN_FREE, DietaryTag.DAIRY_FREE, DietaryTag.HIGH_PROTEIN, DietaryTag.QUICK_MEAL),
            ingredients = listOf(
                Ingredient("ss1", "Лосось слабосолений або печений", 200.0, "г", IngredientGroup.MEAT_FISH),
                Ingredient("ss2", "Авокадо стигле", 1.0, "шт", IngredientGroup.PRODUCE),
                Ingredient("ss3", "Огірок свіжий", 150.0, "г", IngredientGroup.PRODUCE),
                Ingredient("ss4", "Мікс салатного листя", 100.0, "г", IngredientGroup.PRODUCE),
                Ingredient("ss5", "Олія оливкова та лимонний сік", 30.0, "мл", IngredientGroup.SPICES)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Нарізання інгредієнтів",
                    instruction = "Наріжте авокадо та огірок рівними скибками, розберіть лосось на порційні шматочки.",
                    timerSeconds = 0
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Заправлення салату",
                    instruction = "Змішайте зелень з оливковою олією й лимонним соком, викладіть зверху авокадо, огірок та лосось.",
                    timerSeconds = 0
                )
            )
        ),
        Recipe(
            id = "rec-shakshuka",
            title = "Шакшука з томатами, перцем і спеціями",
            subtitle = "Пряний сніданок із яйцями в томатному соусі",
            description = "Ароматна сковорода тушкованих томатів, солодкого перцю, цибулі, зіри й паприки з яйцями, доведеними до ніжного жовтка.",
            category = RecipeCategory.BREAKFAST,
            cuisine = "Близькосхідна",
            difficulty = DifficultyLevel.EASY,
            prepTimeMinutes = 10,
            cookTimeMinutes = 18,
            defaultServings = 2,
            caloriesPerServing = 310,
            proteinGrams = 15,
            fatGrams = 16,
            carbsGrams = 24,
            imageUrl = "https://www.themealdb.com/images/media/meals/g373701551450225.jpg",
            videoUrl = "https://www.youtube.com/watch?v=C-3_jYrfdBU",
            sourceName = "BBC Good Food / TheMealDB",
            sourceUrl = "https://www.bbcgoodfood.com/recipes/7573/spicy-tomato-baked-eggs",
            rating = 4.8,
            dietaryTags = setOf(DietaryTag.VEGETARIAN, DietaryTag.GLUTEN_FREE, DietaryTag.QUICK_MEAL),
            ingredients = listOf(
                Ingredient("sh1", "Томати у власному соку", 400.0, "г", IngredientGroup.PRODUCE),
                Ingredient("sh2", "Перець болгарський червоний", 150.0, "г", IngredientGroup.PRODUCE),
                Ingredient("sh3", "Яйця курячі", 4.0, "шт", IngredientGroup.DAIRY),
                Ingredient("sh4", "Цибуля ріпчаста та часник", 100.0, "г", IngredientGroup.PRODUCE),
                Ingredient("sh5", "Зіра та копчена паприка", 8.0, "г", IngredientGroup.SPICES),
                Ingredient("sh6", "Кінза або петрушка свіжа", 20.0, "г", IngredientGroup.PRODUCE)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Тушкування томатної основи",
                    instruction = "Обсмажте цибулю й перець 6 хвилин, додайте спеції та томати, уварюйте соус на помірному вогні 8 хвилин.",
                    timerSeconds = 480
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Приготування яєць у соусі",
                    instruction = "Зробіть заглиблення в соусі, вбийте яйця, накрийте кришкою й готуйте 5 хвилин до схоплення білка.",
                    timerSeconds = 300
                )
            )
        ),
        Recipe(
            id = "rec-ramen",
            title = "Швидкий соєвий рамен із вареним яйцем",
            subtitle = "Насичений азійський суп із локшиною та зеленою цибулею",
            description = "Пряний бульйон шою на основі соєвого соусу, імбиру й часнику з пружною локшиною рамен та маринованим яйцем.",
            category = RecipeCategory.SOUP,
            cuisine = "Азійська",
            difficulty = DifficultyLevel.MEDIUM,
            prepTimeMinutes = 10,
            cookTimeMinutes = 15,
            defaultServings = 2,
            caloriesPerServing = 435,
            proteinGrams = 19,
            fatGrams = 13,
            carbsGrams = 56,
            imageUrl = "https://www.themealdb.com/images/media/meals/ip5xtp1769779958.jpg",
            videoUrl = "https://www.youtube.com/watch?v=AbJNVnkndS4",
            sourceName = "TheMealDB",
            sourceUrl = "https://www.themealdb.com/meal/53383",
            rating = 4.7,
            dietaryTags = setOf(DietaryTag.DAIRY_FREE, DietaryTag.QUICK_MEAL),
            ingredients = listOf(
                Ingredient("r1", "Локшина рамен", 180.0, "г", IngredientGroup.GROCERY),
                Ingredient("r2", "Яйця курячі", 2.0, "шт", IngredientGroup.DAIRY),
                Ingredient("r3", "Соєвий соус", 40.0, "мл", IngredientGroup.SPICES),
                Ingredient("r4", "Корінь імбиру та часник", 25.0, "г", IngredientGroup.PRODUCE),
                Ingredient("r5", "Цибуля зелена", 35.0, "г", IngredientGroup.PRODUCE),
                Ingredient("r6", "Кунжутна олія", 10.0, "мл", IngredientGroup.SPICES)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Варіння яйця з кремовим жовтком",
                    instruction = "Опустіть яйця в киплячу воду рівно на 6 хвилин 30 секунд, після чого охолодіть у крижаній воді.",
                    timerSeconds = 390
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Приготування бульйону та локшини",
                    instruction = "Прогрійте імбир і часник, влийте 900 мл бульйону та соєвий соус, проваріть 8 хвилин. Окремо відваріть локшину 3 хвилини.",
                    timerSeconds = 480
                ),
                CookingStep(
                    stepNumber = 3,
                    title = "Подача рамену",
                    instruction = "Викладіть локшину в глибокі миски, залийте гарячим бульйоном, додайте половинки яйця, зелену цибулю й кілька крапель кунжутної олії.",
                    timerSeconds = 0
                )
            )
        ),
        Recipe(
            id = "rec-cheesecake",
            title = "Грецький йогуртовий чизкейк із медом",
            subtitle = "Ніжний десерт із вершковим сиром і хрусткою основою",
            description = "Легкий чизкейк на основі грецького йогурту, вершкового сиру, пісочного печива та ароматного квіткового меду.",
            category = RecipeCategory.DESSERT,
            cuisine = "Грецька",
            difficulty = DifficultyLevel.MEDIUM,
            prepTimeMinutes = 20,
            cookTimeMinutes = 40,
            defaultServings = 6,
            caloriesPerServing = 345,
            proteinGrams = 10,
            fatGrams = 19,
            carbsGrams = 34,
            imageUrl = "https://www.themealdb.com/images/media/meals/y2irzl1585563479.jpg",
            videoUrl = "https://www.youtube.com/watch?v=JE8crtueXs8",
            sourceName = "BBC Good Food / TheMealDB",
            sourceUrl = "https://www.bbcgoodfood.com/recipes/honey-yogurt-cheesecake",
            rating = 4.9,
            dietaryTags = setOf(DietaryTag.VEGETARIAN),
            ingredients = listOf(
                Ingredient("ch1", "Йогурт грецький 10%", 300.0, "г", IngredientGroup.DAIRY),
                Ingredient("ch2", "Сир вершковий", 250.0, "г", IngredientGroup.DAIRY),
                Ingredient("ch3", "Печиво пісочне", 160.0, "г", IngredientGroup.GROCERY),
                Ingredient("ch4", "Масло вершкове", 70.0, "г", IngredientGroup.DAIRY),
                Ingredient("ch5", "Мед квітковий", 80.0, "г", IngredientGroup.SPICES),
                Ingredient("ch6", "Яйця курячі", 2.0, "шт", IngredientGroup.DAIRY)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Формування пісочної основи",
                    instruction = "Подрібніть печиво в крихту, змішайте з розтопленим маслом і щільно утрамбуйте на дно роз'ємної форми.",
                    timerSeconds = 0
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Змішування сирно-йогуртової маси",
                    instruction = "З'єднайте вершковий сир, грецький йогурт, мед і яйця до однорідності без інтенсивного збивання.",
                    timerSeconds = 0
                ),
                CookingStep(
                    stepNumber = 3,
                    title = "Випікання та охолодження",
                    instruction = "Випікайте чизкейк при 160 °C протягом 40 хвилин, остудіть у вимкненій духовці та охолодіть перед подачею.",
                    timerSeconds = 2400
                )
            )
        ),
        Recipe(
            id = "rec-brownies",
            title = "Шоколадні брауні з малиною",
            subtitle = "Вологий десерт із темного шоколаду та ягідною кислинкою",
            description = "Насичені шоколадні брауні з хрусткою верхньою скоринкою, м'якою серединкою та свіжою малиною.",
            category = RecipeCategory.DESSERT,
            cuisine = "Американська",
            difficulty = DifficultyLevel.EASY,
            prepTimeMinutes = 15,
            cookTimeMinutes = 25,
            defaultServings = 8,
            caloriesPerServing = 310,
            proteinGrams = 5,
            fatGrams = 18,
            carbsGrams = 33,
            imageUrl = "https://www.themealdb.com/images/media/meals/yypvst1511386427.jpg",
            videoUrl = "https://www.youtube.com/watch?v=Pi89PqsAaAg",
            sourceName = "BBC Good Food / TheMealDB",
            sourceUrl = "https://www.bbcgoodfood.com/recipes/2121648/bestever-chocolate-raspberry-brownies",
            rating = 4.9,
            dietaryTags = setOf(DietaryTag.VEGETARIAN),
            ingredients = listOf(
                Ingredient("br1", "Шоколад чорний 70%", 200.0, "г", IngredientGroup.GROCERY),
                Ingredient("br2", "Масло вершкове", 150.0, "г", IngredientGroup.DAIRY),
                Ingredient("br3", "Яйця курячі", 3.0, "шт", IngredientGroup.DAIRY),
                Ingredient("br4", "Цукор", 180.0, "г", IngredientGroup.GROCERY),
                Ingredient("br5", "Борошно та какао", 110.0, "г", IngredientGroup.GROCERY),
                Ingredient("br6", "Малина свіжа", 150.0, "г", IngredientGroup.FRUITS)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Розтоплення шоколаду",
                    instruction = "Розтопіть чорний шоколад із вершковим маслом на водяній бані до гладкої однорідної текстури.",
                    timerSeconds = 240
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Замішування й випікання",
                    instruction = "Збийте яйця з цукром, введіть теплий шоколад, борошно, какао та малину. Випікайте при 180 °C 25 хвилин.",
                    timerSeconds = 1500
                )
            )
        ),
        Recipe(
            id = "rec-greek-salad",
            title = "Грецький салат із куркою на грилі та кіноа",
            subtitle = "Поживний середземноморський салат із сиром фета",
            description = "Соковите куряче філе гриль у поєднанні з відвареною кіноа, томатами чері, оливками, огірком, фетою та орегано.",
            category = RecipeCategory.SALAD,
            cuisine = "Грецька",
            difficulty = DifficultyLevel.EASY,
            prepTimeMinutes = 12,
            cookTimeMinutes = 15,
            defaultServings = 2,
            caloriesPerServing = 445,
            proteinGrams = 34,
            fatGrams = 18,
            carbsGrams = 35,
            imageUrl = "https://www.themealdb.com/images/media/meals/k29viq1585565980.jpg",
            videoUrl = "https://www.youtube.com/watch?v=akcrkXYr61M",
            sourceName = "BBC Good Food / TheMealDB",
            sourceUrl = "https://www.bbcgoodfood.com/recipes/griddled-chicken-quinoa-greek-salad",
            rating = 4.8,
            dietaryTags = setOf(DietaryTag.GLUTEN_FREE, DietaryTag.HIGH_PROTEIN, DietaryTag.QUICK_MEAL),
            ingredients = listOf(
                Ingredient("gr1", "Куряче філе", 260.0, "г", IngredientGroup.MEAT_FISH),
                Ingredient("gr2", "Кіноа", 120.0, "г", IngredientGroup.GROCERY),
                Ingredient("gr3", "Сир фета", 80.0, "г", IngredientGroup.DAIRY),
                Ingredient("gr4", "Томати чері та огірок", 220.0, "г", IngredientGroup.PRODUCE),
                Ingredient("gr5", "Оливки Каламата", 50.0, "г", IngredientGroup.GROCERY),
                Ingredient("gr6", "Олія оливкова та орегано", 25.0, "мл", IngredientGroup.SPICES)
            ),
            steps = listOf(
                CookingStep(
                    stepNumber = 1,
                    title = "Відварювання кіноа та обсмажування філе",
                    instruction = "Відваріть промиту кіноа протягом 15 хвилин. Обсмажте куряче філе на сковороді-гриль по 5 хвилин із кожного боку.",
                    timerSeconds = 900
                ),
                CookingStep(
                    stepNumber = 2,
                    title = "Збирання салату",
                    instruction = "Змішайте кіноа, овочі, оливки, фету та нарізане куряче філе, заправте оливковою олією й орегано.",
                    timerSeconds = 0
                )
            )
        )
    )

    fun initialShoppingList(): List<ShoppingItem> = listOf(
        ShoppingItem(
            id = "shop-1",
            name = "Буряк столовий",
            amount = 300.0,
            unit = "г",
            group = IngredientGroup.PRODUCE,
            recipeTitle = "Український борщ із буряком та капустою"
        ),
        ShoppingItem(
            id = "shop-2",
            name = "Ягоди свіжі (лохина, малина)",
            amount = 100.0,
            unit = "г",
            group = IngredientGroup.FRUITS,
            recipeTitle = "Пишні панкейки з ягодами та медом"
        ),
        ShoppingItem(
            id = "shop-3",
            name = "Сир Пекоріно Романо",
            amount = 60.0,
            unit = "г",
            group = IngredientGroup.DAIRY,
            recipeTitle = "Паста карбонара з гуанчале"
        )
    )

    fun availableCuisines(recipes: List<Recipe>): List<String> =
        recipes.map { it.cuisine }.distinct().sorted()
}
