package com.munchly.restaurant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Loads sample restaurants on first start.
 * Menu row format: Category|Name|Description|Price|V (veg) or N (non-veg)|B (bestseller) or -|emoji
 */
@Component
public class DataSeeder implements CommandLineRunner {

    // Images are intentionally mapped by menu-item slug so each dish gets the correct type of photo.
    private static final Map<String, String> MENU_IMAGE_URLS = Map.ofEntries(
        Map.entry("paneer-tikka", "/images/menu/paneer-tikka.jpg"),
        Map.entry("chicken-seekh-kebab", "/images/menu/chicken-seekh-kebab.jpg"),
        Map.entry("butter-chicken", "/images/menu/butter-chicken.jpg"),
        Map.entry("dal-makhani", "/images/menu/dal-makhani.jpg"),
        Map.entry("paneer-butter-masala", "/images/menu/paneer-butter-masala.jpg"),
        Map.entry("butter-naan", "/images/menu/butter-naan.jpg"),
        Map.entry("garlic-naan", "/images/menu/garlic-naan.jpg"),
        Map.entry("jeera-rice", "/images/menu/jeera-rice.jpg"),
        Map.entry("gulab-jamun-2-pcs", "/images/menu/gulab-jamun-2-pcs.jpg"),
        Map.entry("hyderabadi-chicken-biryani", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto/FOOD_CATALOG/IMAGES/CMS/2026/1/8/748ae481-646f-45b4-808e-f5deef169b68_663e29f7-23e3-4231-8e9a-dff625040745.jpg"),
        Map.entry("mutton-dum-biryani", "https://antera.com.au/assets/images/dishes/mutton_biryani.jpg"),
        Map.entry("veg-dum-biryani", "https://cdn.uengage.io/uploads/58941/image-5267-1781684952.jpeg"),
        Map.entry("egg-biryani", "https://akash.net.np/uploads/restaurant/food-items-biryani-egg-biryani.jpeg"),
        Map.entry("chicken-65", "https://b.zmtcdn.com/data/dish_photos/d93/960745f1de9e03882b925676d4b2ed93.png"),
        Map.entry("mirchi-ka-salan", "https://images.archanaskitchen.com/images/recipes/indian/main-course/north-indian-vegetarian-recipes/sabzi-recipes/medium_Mirchi_Ka_Salan_Recipe_Chillies_in_Tangy_Spicy_Peanut_Sesame_Curry_2_52cc77a662.jpg"),
        Map.entry("burani-raita", "https://s3-ap-southeast-2.amazonaws.com/customer-australia/newparadise/17600626821568168.jpg"),
        Map.entry("sweet-lassi", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto%2Cw_300%2Ch_300%2Ce_grayscale%2Cc_fit/FOOD_CATALOG/IMAGES/CMS/2025/3/25/6f1c61f2-b001-4520-9480-d0842ac51801_1700903c-3393-478c-8806-9b066bfbe360.jpg"),
        Map.entry("double-ka-meetha", "https://teresasrecipes.com/images/c1a9f949-5afa-471c-b0bd-d1b08c9dec3d.jpg"),
        Map.entry("margherita", "https://www.cokespizza.com/assets/images/margherita-full.webp"),
        Map.entry("farmhouse", "https://pizzado.in/_next/image?q=75&url=https%3A%2F%2Fcb-whatsapp-marketing.s3.amazonaws.com%2Fcategory-images%2Fmerchant-category-images%2FmerchantId_w9qtps95.webp&w=3840"),
        Map.entry("pepperoni-feast", "https://conteudo.imguol.com.br/c/entretenimento/d5/2020/07/10/pizza-1594397305817_v2_4x3.jpg"),
        Map.entry("bbq-chicken", "https://maisonbatata.com/assets/images/1767961843775-3vqrtp6j.webp"),
        Map.entry("cheesy-garlic-bread", "https://myhomemaderecipe.com/assets/images/Easy-Cheesy-Garlic-Bread-hero.jpg?w=768"),
        Map.entry("penne-arrabbiata", "https://sanremo.imgix.net/2023/01/San-Remo_Core-Range_14138_Penne-AllArrabiata-1333x1000.jpg?auto=format&w=2000"),
        Map.entry("white-sauce-pasta", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto%2Cw_300%2Ch_300%2Ce_grayscale%2Cc_fit/FOOD_CATALOG/IMAGES/CMS/2025/11/14/ee6f12cd-7f5d-4582-896a-c3726a494c27_9f469afc-2f8e-4833-96d4-d2771a6999cf.jpg"),
        Map.entry("tiramisu-cup", "https://www.rotaribakes.co.uk/cdn/shop/files/tiramisu.png?v=1764345139&width=1445"),
        Map.entry("cold-coffee", "https://snapcalorie-webflow-website.s3.us-east-2.amazonaws.com/media/food_pics_v2/medium/caramel_iced_latte.jpg"),
        Map.entry("classic-smash-burger", "https://cdn.prod.website-files.com/65ba115b4c88208e69d64fb2/65ecb542a468c4993eaf2ca8_Regular.jpg"),
        Map.entry("crispy-chicken-burger", "https://images.deliveryhero.io/image/fd-pk/Products/97876981.jpg?width=%25s"),
        Map.entry("aloo-tikki-burger", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto%2Cw_300%2Ch_300%2Cc_fit/FOOD_CATALOG/IMAGES/CMS/2026/1/9/dc098193-cb75-4009-ba83-a588421e3625_150b79ee-10df-4df9-ba1b-f88eccc9288d.jpg"),
        Map.entry("double-cheese-veg", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto%2Cw_300%2Ch_300%2Cc_fit/FOOD_CATALOG/IMAGES/CMS/2026/1/9/dc098193-cb75-4009-ba83-a588421e3625_150b79ee-10df-4df9-ba1b-f88eccc9288d.jpg"),
        Map.entry("peri-peri-fries", "https://snapcalorie-webflow-website.s3.us-east-2.amazonaws.com/media/food_pics_v2/medium/nandos_peri_peri_chips.jpg"),
        Map.entry("loaded-nachos", "https://www.skipthedishes.com/_next/image?q=75&url=https%3A%2F%2Fmenu-images-static.skipthedishes.com%2Fimages%2Fresized%2Flarge-b2c381c7247c53a294bb.jpg&w=3840"),
        Map.entry("chicken-wings-6-pcs", "https://tb-static.uber.com/prod/image-proc/processed_images/d7f2e563e5c2ffff88d328f95100cafd/9e31c708e4cf73b6e3ea1bd4a9b6e16b.jpeg"),
        Map.entry("oreo-shake", "https://b.zmtcdn.com/data/pictures/9/20219079/fa307e146ed16e57ffa8e7f338c69f4a.jpg"),
        Map.entry("chocolate-shake", "https://www.kaffebrenneriet.no/Admin/Public/GetImage.ashx?format=webp&image=%2FFiles%2FImages%2FDrikker%2FIskremshakes-1.jpg&width=1280"),
        Map.entry("tonkotsu-ramen", "https://asiatiskarecept.se/japan/tonkotsu-ramen.webp"),
        Map.entry("miso-veg-ramen", "https://enmicocina.com/api/media/file/ramen-vegano-de-miso.jpg"),
        Map.entry("california-roll-8-pcs", "https://cdn.prod.website-files.com/665c532cc9944a621d8ee5ae/6849763e8fe531f8c9f46735_66785062517758af7bb5b03d_1_familie_pakke_62_biter.jpeg"),
        Map.entry("veg-maki-8-pcs", "https://cdn.prod.website-files.com/665c532cc9944a621d8ee5ae/6849763e8fe531f8c9f46735_66785062517758af7bb5b03d_1_familie_pakke_62_biter.jpeg"),
        Map.entry("teriyaki-chicken-bowl", "https://snapcalorie-webflow-website.s3.us-east-2.amazonaws.com/media/food_pics_v2/medium/chicken_teriyaki_don.jpg"),
        Map.entry("tofu-katsu-bowl", "https://static.wixstatic.com/media/3832a6_fc97d83c69ff4ea39918810b6ecff920~mv2.jpg/v1/fill/w_1000%2Ch_1000%2Cal_c%2Cq_85%2Cusm_0.66_1.00_0.01/3832a6_fc97d83c69ff4ea39918810b6ecff920~mv2.jpg"),
        Map.entry("chicken-gyoza-5-pcs", "https://snapcalorie-webflow-website.s3.us-east-2.amazonaws.com/media/recipe_pics_v2/medium/chicken_gyoza.jpg"),
        Map.entry("veg-gyoza-5-pcs", "https://snapcalorie-webflow-website.s3.us-east-2.amazonaws.com/media/recipe_pics_v2/medium/vegetable_gyoza.jpg"),
        Map.entry("iced-matcha", "https://cdn.shopify.com/s/files/1/0610/6038/2973/files/broccoli_sprouts_juice_1_1000x.png?v=1773073721"),
        Map.entry("masala-dosa", "https://154630363.cdn6.editmysite.com/uploads/1/5/4/6/154630363/XSWPR3Z73RCKZWWDDDQCERAH.png?optimize=medium&width=640"),
        Map.entry("ghee-roast-dosa", "https://154630363.cdn6.editmysite.com/uploads/1/5/4/6/154630363/XSWPR3Z73RCKZWWDDDQCERAH.png?optimize=medium&width=640"),
        Map.entry("mysore-masala-dosa", "https://154630363.cdn6.editmysite.com/uploads/1/5/4/6/154630363/XSWPR3Z73RCKZWWDDDQCERAH.png?optimize=medium&width=640"),
        Map.entry("cheese-dosa", "https://154630363.cdn6.editmysite.com/uploads/1/5/4/6/154630363/XSWPR3Z73RCKZWWDDDQCERAH.png?optimize=medium&width=640"),
        Map.entry("idli-sambar-3-pcs", "https://b.zmtcdn.com/data/pictures/chains/9/22723769/2fd1fa60d5d77adcd6cd14f99b7f0dad.jpg"),
        Map.entry("medu-vada-2-pcs", "https://b.zmtcdn.com/data/pictures/chains/9/22723769/2fd1fa60d5d77adcd6cd14f99b7f0dad.jpg"),
        Map.entry("curd-rice", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto/oldxr2uynkewrxsdov9b"),
        Map.entry("lemon-rice", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto/FOOD_CATALOG/IMAGES/CMS/2025/9/17/9f753cff-c18d-4eb9-a3e4-9d71a8a14b6c_7dc2615c-de26-44df-84d5-9e6456680c69.jpg"),
        Map.entry("filter-coffee", "https://cdn.sanity.io/images/ocl5w36p/prod5/16493813e001d5cf9c4f60ef59b242d4070bc91d-1093x900.jpg?auto=format&dpr=2&w=480"),
        Map.entry("rava-kesari", "https://www.clubmahindra.com/blog/images/Rava-Kesari-resized.jpg"),
        Map.entry("quinoa-power-bowl", "https://itsonly.recipes/images/recipeimages/quinoa-and-black-bean-power-bowl.webp"),
        Map.entry("falafel-hummus-bowl", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto%2Cw_240%2Ch_240/ae9044b07df3431065de361a8c04df1b"),
        Map.entry("paneer-tikka-salad", "https://recipesgurucooking.com/wp-content/uploads/2025/05/image-3072.png"),
        Map.entry("greek-salad", "https://d2vjhs63o39ox4.cloudfront.net/fit-in/1200x1200/product-images/insomniaclujgmailcom/1770186723524-salata%20insomnia.png"),
        Map.entry("hummus-veg-wrap", "https://d3s8tbcesxr4jm.cloudfront.net/recipe-images/ic-1/garden-fresh-mediterranean-hummus-wrap-with-crispy-vegetables.jpg"),
        Map.entry("berry-blast-smoothie", "https://aromascafeandrestaurant.com.au/cdn/shop/files/Mixed_Berry_Smoothie_600x600_crop_center.png?v=1780912335"),
        Map.entry("mango-oat-smoothie", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto%2Cw_300%2Ch_300%2Cc_fit/FOOD_CATALOG/IMAGES/CMS/2025/7/22/90546bbd-4b50-44ea-a1fe-55a18b2780c3_75f9044e-0366-4f8f-9a06-dcf08c761686.jpg"),
        Map.entry("cold-pressed-orange-juice", "https://quecomestible.com/imagenes/zumo-de-naranja-nfc-que-es-beneficios-y-por-que-es-distinto-al-zumo-convencional-1768382302-680x580.jpg"),
        Map.entry("chia-pudding", "https://cdn.guterezepte.com/images/8fd0f2e4-4165-4bdb-80b0-d93d88822951_U4_97bef1f0.webp"),
        Map.entry("belgian-chocolate-truffle-slice", "https://arc-anglerfish-washpost-prod-washpost.s3.amazonaws.com/public/VPD57SVU6MI6ZA2YECVBMNK7WQ.jpg"),
        Map.entry("red-velvet-slice", "https://www.francoislambert.one/cdn/shop/articles/gateau_red_velvet.webp?v=1729621043"),
        Map.entry("blueberry-cheesecake-jar", "https://legnext.ai/_next/image?q=90&url=https%3A%2F%2Fcdn.legnext.ai%2F2026%2F04%2F03%2Feee0325d61a3244d23cb644a1d516a75.webp&w=3840"),
        Map.entry("biscoff-cheesecake-jar", "https://b.zmtcdn.com/data/dish_photos/418/f2e5886feee3dd4f9a5c95062d32c418.png"),
        Map.entry("brownie-with-ice-cream", "https://dspotdessert.com/assets/uploads/12275_198.jpg"),
        Map.entry("nutella-waffle", "https://www.nutella.com/fr/sites/nutella20_fr/files/2021-08/gaufres_3.jpeg?t=1776412027"),
        Map.entry("hot-chocolate", "https://kopimanyar.menu-kopi.id/img/Hot%20Chocolate.png"),
        Map.entry("iced-caramel-latte", "https://snapcalorie-webflow-website.s3.us-east-2.amazonaws.com/media/food_pics_v2/medium/caramel_iced_latte.jpg")
    );

    private static final Map<String, String> RESTAURANT_IMAGE_URLS = Map.ofEntries(
        Map.entry("spice-route-kitchen", "/images/menu/butter-chicken.jpg"),
        Map.entry("dum-biryani-house", "https://media-assets.swiggy.com/swiggy/image/upload/fl_lossy%2Cf_auto%2Cq_auto/FOOD_CATALOG/IMAGES/CMS/2026/1/8/748ae481-646f-45b4-808e-f5deef169b68_663e29f7-23e3-4231-8e9a-dff625040745.jpg"),
        Map.entry("dough-co-pizzeria", "https://www.cokespizza.com/assets/images/margherita-full.webp"),
        Map.entry("the-burger-lab", "https://cdn.prod.website-files.com/65ba115b4c88208e69d64fb2/65ecb542a468c4993eaf2ca8_Regular.jpg"),
        Map.entry("tokyo-bowl", "https://asiatiskarecept.se/japan/tonkotsu-ramen.webp"),
        Map.entry("dosa-republic", "https://154630363.cdn6.editmysite.com/uploads/1/5/4/6/154630363/XSWPR3Z73RCKZWWDDDQCERAH.png?optimize=medium&width=640"),
        Map.entry("green-bowl-co", "https://itsonly.recipes/images/recipeimages/quinoa-and-black-bean-power-bowl.webp"),
        Map.entry("sweet-tooth-studio", "https://arc-anglerfish-washpost-prod-washpost.s3.amazonaws.com/public/VPD57SVU6MI6ZA2YECVBMNK7WQ.jpg")
    );

    private final RestaurantRepository repository;

    public DataSeeder(RestaurantRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            // Preserve existing catalog data; only fill image fields added for this update.
            repository.saveAll(repository.findAll().stream().map(DataSeeder::addMissingImages).toList());
            return;
        }
        repository.saveAll(List.of(
            r("Spice Route Kitchen", "North Indian,Biryani", 4.4, 32, 600, "Central Market", "20% OFF up to ₹100", false, "🍛", "#C2410C",
                "Starters|Paneer Tikka|Charred cottage cheese with mint chutney|249|V|B|🍢",
                "Starters|Chicken Seekh Kebab|Minced chicken skewers with smoky spices|279|N|-|🍢",
                "Mains|Butter Chicken|Slow-cooked in a tomato and cream gravy|329|N|B|🍛",
                "Mains|Dal Makhani|Black lentils simmered overnight, finished with butter|259|V|-|🥘",
                "Mains|Paneer Butter Masala|Soft paneer in a rich tomato gravy|289|V|-|🧀",
                "Breads|Butter Naan|Tandoor baked and brushed with butter|55|V|-|🫓",
                "Breads|Garlic Naan|Topped with roasted garlic and coriander|65|V|B|🫓",
                "Rice|Jeera Rice|Basmati rice tempered with cumin|149|V|-|🍚",
                "Desserts|Gulab Jamun (2 pcs)|Warm milk dumplings in rose syrup|99|V|-|🍮"),
            r("Dum Biryani House", "Biryani,North Indian", 4.5, 38, 550, "Old Town", "Flat ₹75 OFF above ₹399", false, "🍚", "#B45309",
                "Biryani|Hyderabadi Chicken Biryani|Sealed and slow-cooked with saffron and whole spices|299|N|B|🍗",
                "Biryani|Mutton Dum Biryani|Tender mutton layered with fragrant basmati|389|N|-|🍖",
                "Biryani|Veg Dum Biryani|Seasonal vegetables and paneer, dum cooked|239|V|-|🥕",
                "Biryani|Egg Biryani|Boiled eggs tossed in masala, layered with rice|219|N|-|🥚",
                "Starters|Chicken 65|Crisp fried chicken with curry leaf and chilli|219|N|-|🍗",
                "Sides|Mirchi Ka Salan|Peanut and sesame gravy with green chillies|89|V|-|🌶️",
                "Sides|Burani Raita|Whipped curd with garlic and mint|59|V|-|🥣",
                "Drinks|Sweet Lassi|Thick, chilled and lightly sweet|79|V|-|🥛",
                "Desserts|Double Ka Meetha|Fried bread pudding with condensed milk|119|V|B|🍮"),
            r("Dough & Co. Pizzeria", "Pizza,Italian", 4.3, 28, 700, "Riverside", "60% OFF up to ₹120", false, "🍕", "#BE123C",
                "Pizzas|Margherita|San Marzano tomato, mozzarella and basil|299|V|B|🍕",
                "Pizzas|Farmhouse|Capsicum, onion, mushroom and sweet corn|379|V|-|🍕",
                "Pizzas|Pepperoni Feast|Double pepperoni and mozzarella|429|N|B|🍕",
                "Pizzas|BBQ Chicken|Smoky BBQ sauce with grilled chicken and onion|419|N|-|🍕",
                "Sides|Cheesy Garlic Bread|Baked with garlic butter and mozzarella|149|V|B|🥖",
                "Pasta|Penne Arrabbiata|Spicy tomato sauce with chilli flakes|259|V|-|🍝",
                "Pasta|White Sauce Pasta|Creamy parmesan sauce with herbs|279|V|-|🍝",
                "Desserts|Tiramisu Cup|Coffee-soaked sponge with mascarpone|169|V|-|🍮",
                "Drinks|Cold Coffee|Blended with ice cream|129|V|-|🧋"),
            r("The Burger Lab", "Burgers,Fast Food", 4.2, 24, 450, "Tech Park", "Combos from ₹199", false, "🍔", "#B91C1C",
                "Burgers|Classic Smash Burger|Two smashed patties, cheddar and house sauce|189|N|B|🍔",
                "Burgers|Crispy Chicken Burger|Buttermilk fried chicken with slaw|209|N|-|🍔",
                "Burgers|Aloo Tikki Burger|Spiced potato patty with mint mayo|129|V|-|🍔",
                "Burgers|Double Cheese Veg|Veg patty with two cheese slices|169|V|-|🍔",
                "Sides|Peri Peri Fries|Crispy fries tossed in peri peri seasoning|99|V|B|🍟",
                "Sides|Loaded Nachos|Tortilla chips with cheese sauce and salsa|159|V|-|🧀",
                "Sides|Chicken Wings (6 pcs)|Hot and sticky glaze|229|N|-|🍗",
                "Shakes|Oreo Shake|Thick shake with cookie crumble|149|V|-|🥤",
                "Shakes|Chocolate Shake|Belgian chocolate and vanilla ice cream|139|V|-|🥤"),
            r("Tokyo Bowl", "Asian,Chinese", 4.4, 35, 800, "Central Market", "Free dessert above ₹599", false, "🍜", "#0F766E",
                "Ramen|Tonkotsu Ramen|Rich pork broth, noodles, egg and spring onion|349|N|B|🍜",
                "Ramen|Miso Veg Ramen|Miso broth with tofu, corn and mushrooms|299|V|-|🍜",
                "Sushi|California Roll (8 pcs)|Crab stick, avocado and cucumber|329|N|-|🍣",
                "Sushi|Veg Maki (8 pcs)|Cucumber, carrot and avocado roll|279|V|-|🍣",
                "Rice Bowls|Teriyaki Chicken Bowl|Glazed chicken over steamed rice|319|N|B|🍱",
                "Rice Bowls|Tofu Katsu Bowl|Crumb fried tofu with katsu sauce|289|V|-|🍱",
                "Starters|Chicken Gyoza (5 pcs)|Pan-seared dumplings with soy dip|199|N|-|🥟",
                "Starters|Veg Gyoza (5 pcs)|Cabbage and mushroom dumplings|179|V|-|🥟",
                "Drinks|Iced Matcha|Matcha with milk over ice|159|V|-|🍵"),
            r("Dosa Republic", "South Indian", 4.6, 22, 350, "Riverside", "20% OFF", true, "🥞", "#15803D",
                "Dosas|Masala Dosa|Crisp dosa with spiced potato filling|119|V|B|🥞",
                "Dosas|Ghee Roast Dosa|Paper thin and roasted in ghee|139|V|-|🥞",
                "Dosas|Mysore Masala Dosa|Red chutney spread with potato masala|149|V|-|🥞",
                "Dosas|Cheese Dosa|Melted cheese folded inside|159|V|-|🧀",
                "Idli & Vada|Idli Sambar (3 pcs)|Steamed rice cakes with sambar and chutneys|89|V|-|⚪",
                "Idli & Vada|Medu Vada (2 pcs)|Crisp outside, fluffy inside|99|V|B|🍩",
                "Rice|Curd Rice|Cooling curd rice with pomegranate|99|V|-|🍚",
                "Rice|Lemon Rice|Tempered with peanuts and curry leaves|109|V|-|🍋",
                "Beverages|Filter Coffee|Strong decoction with frothy milk|59|V|B|☕",
                "Desserts|Rava Kesari|Semolina sweet with saffron and cashew|79|V|-|🍮"),
            r("Green Bowl Co.", "Healthy,Salads", 4.1, 26, 500, "Tech Park", "Free delivery", true, "🥗", "#4D7C0F",
                "Bowls|Quinoa Power Bowl|Quinoa, roasted veg, chickpeas and tahini|279|V|B|🥗",
                "Bowls|Falafel Hummus Bowl|Falafel, hummus, pickled onion and greens|269|V|-|🧆",
                "Salads|Paneer Tikka Salad|Grilled paneer on crunchy greens|259|V|-|🥗",
                "Salads|Greek Salad|Cucumber, olives, feta and oregano|229|V|-|🥒",
                "Wraps|Hummus Veg Wrap|Whole wheat wrap with grilled vegetables|189|V|-|🌯",
                "Smoothies|Berry Blast Smoothie|Mixed berries, yogurt and honey|179|V|B|🫐",
                "Smoothies|Mango Oat Smoothie|Alphonso mango with oats|169|V|-|🥭",
                "Juices|Cold Pressed Orange Juice|No sugar, no water added|129|V|-|🍊",
                "Desserts|Chia Pudding|Coconut milk, chia and mango|139|V|-|🥥"),
            r("Sweet Tooth Studio", "Desserts,Beverages", 4.5, 20, 400, "Old Town", "Flat ₹50 OFF", true, "🍰", "#A21CAF",
                "Cakes|Belgian Chocolate Truffle (slice)|Dense chocolate cake with ganache|149|V|B|🍰",
                "Cakes|Red Velvet (slice)|Cream cheese frosting|139|V|-|🍰",
                "Jars|Blueberry Cheesecake Jar|Baked cheesecake with blueberry compote|169|V|-|🫙",
                "Jars|Biscoff Cheesecake Jar|Caramelised biscuit crumble|179|V|B|🫙",
                "Hot Desserts|Brownie with Ice Cream|Warm brownie, vanilla scoop, chocolate sauce|189|V|B|🍨",
                "Hot Desserts|Nutella Waffle|Crisp waffle with Nutella and banana|199|V|-|🧇",
                "Beverages|Hot Chocolate|Thick and velvety|149|V|-|☕",
                "Beverages|Iced Caramel Latte|Espresso, milk and salted caramel|169|V|-|🧋")
        ));
    }

    private static Restaurant r(String name, String cuisines, double rating, int mins, int cost, String area,
                                String offer, boolean pureVeg, String emoji, String accent, String... rows) {
        List<MenuItem> menu = new ArrayList<>();
        for (String row : rows) {
            String[] p = row.split("\\|");
            String itemId = slug(p[1]);
            menu.add(new MenuItem(itemId, p[1], p[2], Double.parseDouble(p[3]),
                    p[4].equals("V"), p[0], p[5].equals("B"), p[6], MENU_IMAGE_URLS.get(itemId)));
        }
        return new Restaurant(null, name, List.of(cuisines.split(",")), rating, mins, cost, area,
                offer, pureVeg, emoji, accent, restaurantImageFor(name), menu);
    }

    private static Restaurant addMissingImages(Restaurant r) {
        List<MenuItem> menu = r.menu() == null ? List.of() : r.menu().stream()
                .map(m -> new MenuItem(m.id(), m.name(), m.description(), m.price(), m.veg(),
                        m.category(), m.bestseller(), m.emoji(),
                        hasImage(m.imageUrl()) ? m.imageUrl() : MENU_IMAGE_URLS.getOrDefault(m.id(), MENU_IMAGE_URLS.get(slug(m.name())))))
                .toList();
        String imageUrl = hasImage(r.imageUrl()) ? r.imageUrl() : restaurantImageFor(r.name());
        return new Restaurant(r.id(), r.name(), r.cuisines(), r.rating(), r.deliveryMins(), r.costForTwo(),
                r.area(), r.offer(), r.pureVeg(), r.emoji(), r.accent(), imageUrl, menu);
    }

    private static boolean hasImage(String imageUrl) {
        return imageUrl != null && !imageUrl.isBlank();
    }

    private static String restaurantImageFor(String name) {
        return RESTAURANT_IMAGE_URLS.get(slug(name));
    }

    private static String slug(String s) {
        return s.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}
