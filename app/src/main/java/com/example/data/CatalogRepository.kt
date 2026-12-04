package com.example.data

import com.example.model.CatalogEntity
import com.example.model.CategoryId
import com.example.model.InteractiveItem
import com.example.model.InteractiveItemGroup

object CatalogRepository {
    val interactiveItems: List<InteractiveItem> = listOf(
        // Food
        InteractiveItem("apple", "food_fruit", InteractiveItemGroup.FOOD, "تفاحة", "Apple", "Pomme", "#EF4444"),
        InteractiveItem("carrot", "food_carrot", InteractiveItemGroup.FOOD, "جزرة", "Carrot", "Carotte", "#F97316"),
        InteractiveItem("fish", "food_fish", InteractiveItemGroup.FOOD, "سمكة", "Fish", "Poisson", "#38BDF8"),
        InteractiveItem("strawberry", "food_berry", InteractiveItemGroup.FOOD, "فراولة", "Strawberry", "Fraise", "#EC4899"),
        InteractiveItem("wheat", "food_grain", InteractiveItemGroup.FOOD, "قمح", "Wheat", "Blé", "#FBBF24"),
        InteractiveItem("flower", "food_flora", InteractiveItemGroup.FOOD, "زهرة", "Flower", "Fleur", "#F472B6"),
        InteractiveItem("energy", "food_energy", InteractiveItemGroup.FOOD, "طاقة", "Energy", "Énergie", "#FACC15"),
        // Drink
        InteractiveItem("water", "drink_water", InteractiveItemGroup.DRINK, "ماء", "Water", "Eau", "#0EA5E9"),
        InteractiveItem("juice", "drink_juice", InteractiveItemGroup.DRINK, "عصير", "Juice", "Jus", "#F59E0B"),
        // Items
        InteractiveItem("lantern", "item_lantern", InteractiveItemGroup.ITEMS, "فانوس", "Lantern", "Lanterne", "#F59E0B"),
        InteractiveItem("compass", "item_compass", InteractiveItemGroup.ITEMS, "بوصلة", "Compass", "Boussole", "#38BDF8"),
        InteractiveItem("plant", "item_plant", InteractiveItemGroup.ITEMS, "نبتة", "Plant", "Plante", "#10B981")
    )

    val defaultEntities: List<CatalogEntity> = listOf(
        CatalogEntity(
            id = "panda",
            category = CategoryId.ANIMALS,
            iconKey = "animal_panda",
            nameAr = "باندا عملاق",
            nameEn = "Giant Panda",
            nameFr = "Panda Géant",
            factAr = "يقضي الباندا قرابة 12 ساعة يومياً في مضغ الخيزران والأعشاب الغنية بالألياف.",
            factEn = "Giant pandas spend around 12 hours every day munching bamboo and fresh shoots.",
            factFr = "Le panda géant passe environ 12 heures par jour à manger du bambou.",
            mass = 1.15f,
            modelType = "panda",
            primaryColorHex = "#F8FAFC",
            accentColorHex = "#1E293B"
        ),
        CatalogEntity(
            id = "lion",
            category = CategoryId.ANIMALS,
            iconKey = "animal_lion",
            nameAr = "أسد السافانا",
            nameEn = "Savanna Lion",
            nameFr = "Lion de Savane",
            factAr = "يصل زئير الأسد البالغ إلى مسافة تتجاوز 8 كيلومترات عبر السهول المفتوحة.",
            factEn = "An adult lion's roar can travel more than 8 kilometers across open plains.",
            factFr = "Le rugissement d'un lion adulte s'entend à plus de 8 kilomètres.",
            mass = 1.45f,
            modelType = "lion",
            primaryColorHex = "#F59E0B",
            accentColorHex = "#92400E"
        ),
        CatalogEntity(
            id = "dolphin",
            category = CategoryId.ANIMALS,
            iconKey = "animal_dolphin",
            nameAr = "دلفين المحيط",
            nameEn = "Ocean Dolphin",
            nameFr = "Dauphin Océanique",
            factAr = "تستخدم الدلافين الصدى الصوتي فائق الدقة لتحديد مواقع الأسماك في الأعماق.",
            factEn = "Dolphins use precision acoustic echolocation to navigate and locate fish underwater.",
            factFr = "Les dauphins utilisent l'écholocalisation acoustique pour naviguer sous l'eau.",
            mass = 0.95f,
            modelType = "dolphin",
            primaryColorHex = "#38BDF8",
            accentColorHex = "#0284C7"
        ),
        CatalogEntity(
            id = "trex",
            category = CategoryId.DINOSAURS,
            iconKey = "dino_trex",
            nameAr = "تي ريكس 4D",
            nameEn = "T-Rex 4D",
            nameFr = "T-Rex 4D",
            factAr = "امتلك التيرانوصور ريكس أقوى عضة بين جميع الحيوانات البرية في التاريخ.",
            factEn = "Tyrannosaurus rex possessed one of the strongest bite forces of any land predator.",
            factFr = "Le Tyrannosaurus rex possédait l'une des mâchoires les plus puissantes de l'histoire.",
            mass = 2.4f,
            modelType = "trex",
            primaryColorHex = "#10B981",
            accentColorHex = "#065F46"
        ),
        CatalogEntity(
            id = "triceratops",
            category = CategoryId.DINOSAURS,
            iconKey = "dino_triceratops",
            nameAr = "ترايسيراتوبس",
            nameEn = "Triceratops",
            nameFr = "Tricératops",
            factAr = "استخدمت قرونه الثلاثة ودرعه العظمي للدفاع أمام مفترسات العصر الطباشيري.",
            factEn = "Its three sharp horns and bony frill formed a natural shield against predators.",
            factFr = "Ses trois cornes et sa collerette osseuse le protégeaient des prédateurs.",
            mass = 2.2f,
            modelType = "triceratops",
            primaryColorHex = "#4F8CFF",
            accentColorHex = "#1D4ED8"
        ),
        CatalogEntity(
            id = "lantern_obj",
            category = CategoryId.OBJECTS,
            iconKey = "obj_lantern",
            nameAr = "فانوس بلوري",
            nameEn = "Crystal Lantern",
            nameFr = "Lanterne Cristal",
            factAr = "تحاكي انكسار الضوء عبر الموشورات الهندسية بظلال وتوهج نيوني متغير.",
            factEn = "Demonstrates optical refraction through faceted crystal faces with dynamic neon glow.",
            factFr = "Illustre la réfraction optique à travers des facettes cristallines lumineuses.",
            mass = 0.8f,
            modelType = "lantern",
            primaryColorHex = "#FBBF24",
            accentColorHex = "#EA580C"
        ),
        CatalogEntity(
            id = "compass_obj",
            category = CategoryId.OBJECTS,
            iconKey = "obj_compass",
            nameAr = "بوصلة ملاحية",
            nameEn = "Astro Compass",
            nameFr = "Boussole Astro",
            factAr = "تصطف الإبرة المغناطيسية مع خطوط المجال المغناطيسي للأرض لتحديد الشمال.",
            factEn = "Its magnetized needle aligns with Earth's magnetic field lines toward true magnetic north.",
            factFr = "Son aiguille aimantée s'aligne sur le champ magnétique terrestre.",
            mass = 0.75f,
            modelType = "compass",
            primaryColorHex = "#FBBF24",
            accentColorHex = "#38BDF8"
        ),
        CatalogEntity(
            id = "sportscar",
            category = CategoryId.VEHICLES,
            iconKey = "veh_sportscar",
            nameAr = "سيارة نيون رياضية",
            nameEn = "Neon Hypercar",
            nameFr = "Hypercar Néon",
            factAr = "تصميم انسيابي يقلل مقاومة الهواء ويزيد القوة السفلية عند السرعات العالية.",
            factEn = "Aerodynamic bodywork minimizes drag while generating downforce at high velocity.",
            factFr = "Une carrosserie aérodynamique réduit la traînée et augmente l'appui à haute vitesse.",
            mass = 1.85f,
            modelType = "sportscar",
            primaryColorHex = "#2563EB",
            accentColorHex = "#38BDF8"
        ),
        CatalogEntity(
            id = "rover",
            category = CategoryId.VEHICLES,
            iconKey = "veh_rover",
            nameAr = "مركبة استكشاف",
            nameEn = "Cyber Rover",
            nameFr = "Rover Cyber",
            factAr = "نظام تعليق سداسي العجلات مصمم لتسلق التضاريس الصخرية للكواكب البعيدة.",
            factEn = "Six-wheel rocker-bogie suspension climbs steep rocky terrain on distant worlds.",
            factFr = "Sa suspension à six roues franchit les terrains rocheux des planètes lointaines.",
            mass = 1.6f,
            modelType = "rover",
            primaryColorHex = "#F59E0B",
            accentColorHex = "#38BDF8"
        ),
        CatalogEntity(
            id = "earth",
            category = CategoryId.SPACE,
            iconKey = "space_earth",
            nameAr = "كوكب الأرض",
            nameEn = "Planet Earth",
            nameFr = "Planète Terre",
            factAr = "تغطي المياه نحو 71% من سطح الأرض ويدور حول محوره كل 24 ساعة.",
            factEn = "Oceans cover 71% of Earth's surface while the planet spins once every 24 hours.",
            factFr = "Les océans couvrent 71 % de la Terre qui tourne sur elle-même en 24 heures.",
            mass = 2.6f,
            modelType = "earth",
            primaryColorHex = "#2563EB",
            accentColorHex = "#10B981"
        ),
        CatalogEntity(
            id = "saturn",
            category = CategoryId.SPACE,
            iconKey = "space_saturn",
            nameAr = "كوكب زحل",
            nameEn = "Ringed Saturn",
            nameFr = "Saturne",
            factAr = "تتكون حلقات زحل الشهيرة من مليارات جزيئات الجليد والصخور الكونية.",
            factEn = "Saturn's iconic rings consist of billions of icy particles and cosmic rock fragments.",
            factFr = "Les anneaux de Saturne sont formés de milliards de particules de glace et de roche.",
            mass = 2.5f,
            modelType = "saturn",
            primaryColorHex = "#FBBF24",
            accentColorHex = "#9333EA"
        ),
        CatalogEntity(
            id = "rocket",
            category = CategoryId.SPACE,
            iconKey = "space_rocket",
            nameAr = "صاروخ الفضاء",
            nameEn = "Orbital Rocket",
            nameFr = "Fusée Orbitale",
            factAr = "تحتاج الصواريخ إلى سرعة إفلات تتجاوز 11.2 كم/ث للخروج من جاذبية الأرض.",
            factEn = "Rockets accelerate beyond 11.2 km/s escape velocity to break free of Earth's gravity.",
            factFr = "Les fusées dépassent 11,2 km/s pour échapper à la gravité terrestre.",
            mass = 1.9f,
            modelType = "rocket",
            primaryColorHex = "#F8FAFC",
            accentColorHex = "#EF4444"
        ),
        CatalogEntity(
            id = "robot",
            category = CategoryId.MORE,
            iconKey = "more_robot",
            nameAr = "روبوت تعليمي",
            nameEn = "Astro Robot",
            nameFr = "Robot Astro",
            factAr = "يدمج المستشعرات البصرية ومحركات العزم للتفاعل الذكي مع البيئة المحيطة.",
            factEn = "Combines optical sensors and torque actuators for responsive interactive kinematics.",
            factFr = "Combine capteurs optiques et actionneurs pour une cinématique réactive.",
            mass = 1.3f,
            modelType = "robot",
            primaryColorHex = "#38BDF8",
            accentColorHex = "#9333EA"
        ),
        CatalogEntity(
            id = "pyramid",
            category = CategoryId.MORE,
            iconKey = "more_pyramid",
            nameAr = "هرم الكريستال",
            nameEn = "Solar Pyramid",
            nameFr = "Pyramide Solaire",
            factAr = "تتوازن أوجه الهرم الأربعة بدقة هندسية محاذية للاتجاهات الأصلية الأربعة.",
            factEn = "Four triangular faces converge symmetrically with cardinal geometric alignment.",
            factFr = "Ses quatre faces triangulaires s'alignent avec les points cardinaux.",
            mass = 2.1f,
            modelType = "pyramid",
            primaryColorHex = "#FBBF24",
            accentColorHex = "#F59E0B"
        )
    )
}
