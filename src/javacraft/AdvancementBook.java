package javacraft;

import java.util.*;

final class AdvancementBook {
    private static final Map<String,Node> BY_ID = new HashMap<>();
    private static final Map<String,Integer> ICONS = new HashMap<>();
    record Node(String id, int tab, int depth, int row, String parent, String item, String title,
                String description, int frame, boolean hidden, int xp, String path) {
        int icon() {
            return ICONS.computeIfAbsent(item, key -> {
                if (key.equals("potion")) key = "potion_healing";
                for (int i = 1; i < Item.key.length; i++) if (key.equals(Item.key[i])) return i;
                return Block.GRASS;
            });
        }
        String tooltip(World world, float width) {
            StringBuilder s = new StringBuilder(world.advancements.contains(id) ? "§6✓ " : "§f").append(title);
            String color = frame == 2 ? "§d" : "§a";
            String line = "";
            for (String word : description.split(" ")) {
                if (!line.isEmpty() && Font.width(line + " " + word, 1) > width) {
                    s.append("\n").append(color).append(line);
                    line = "";
                }
                line += (line.isEmpty() ? "" : " ") + word;
            }
            s.append("\n").append(color).append(line);
            int total = AdvancementProgress.goal(id);
            if (total > 0) s.append("\n§7Прогресс  ").append(world.advancements.contains(id) ? total : world.progress.count(id)).append(" / ").append(total);
            if (xp > 0) s.append("\n§e+").append(xp).append(" опыта");
            return s.toString();
        }
    }
    static Node find(String key) {
        if (key == null) return null;
        return BY_ID.get(switch(key) {
            case "diamonds" -> "mine_diamond";
            case "enter_end" -> "end_root";
            case "end_gateway" -> "enter_end_gateway";
            case "sniper" -> "sniper_duel";
            case "monster_hunter" -> "kill_a_mob";
            case "sweet_dreams" -> "sleep_in_bed";
            case "postmortal" -> "totem_of_undying";
            default -> key;
        });
    }

    static final Node[] ALL = {
        new Node("root", 0, 0, 5, null, "grass_block", "Minecraft", "Получите верстак", 0, false, 0, "story/root"),
        new Node("mine_stone", 0, 1, 5, "root", "wooden_pickaxe", "Каменный век", "Получите булыжник, колотый глубинный сланец или чернит", 0, false, 0, "story/mine_stone"),
        new Node("upgrade_tools", 0, 2, 5, "mine_stone", "stone_pickaxe", "Обновка!", "Получите каменную кирку", 0, false, 0, "story/upgrade_tools"),
        new Node("smelt_iron", 0, 3, 5, "upgrade_tools", "iron_ingot", "Куй железо...", "Получите железный слиток", 0, false, 0, "story/smelt_iron"),
        new Node("iron_tools", 0, 4, 1, "smelt_iron", "iron_pickaxe", "И кирка без дела ржавеет", "Получите железную кирку", 0, false, 0, "story/iron_tools"),
        new Node("mine_diamond", 0, 5, 1, "iron_tools", "diamond", "Алмазы!", "Получите алмаз", 0, false, 0, "story/mine_diamond"),
        new Node("enchant_item", 0, 6, 0, "mine_diamond", "enchanted_book", "Чародей", "Зачаруйте предмет на столе зачарований", 0, false, 0, "story/enchant_item"),
        new Node("shiny_gear", 0, 6, 2, "mine_diamond", "diamond_chestplate", "Осыпь меня алмазами", "Получите любую часть алмазной брони", 0, false, 0, "story/shiny_gear"),
        new Node("lava_bucket", 0, 4, 5, "smelt_iron", "lava_bucket", "Горячая штучка", "Наберите лаву в ведро", 0, false, 0, "story/lava_bucket"),
        new Node("form_obsidian", 0, 5, 5, "lava_bucket", "obsidian", "Две стихии", "Получите блок обсидиана", 0, false, 0, "story/form_obsidian"),
        new Node("enter_the_nether", 0, 6, 5, "form_obsidian", "flint_and_steel", "Огненные недра", "Войдите в Незер", 0, false, 0, "story/enter_the_nether"),
        new Node("cure_zombie_villager", 0, 7, 4, "enter_the_nether", "golden_apple", "Доктор для зомби", "Вылечите зомби-жителя слабостью и золотым яблоком", 1, false, 0, "story/cure_zombie_villager"),
        new Node("follow_ender_eye", 0, 7, 6, "enter_the_nether", "ender_eye", "Недреманное око", "Найдите подземную крепость с порталом Энда", 0, false, 0, "story/follow_ender_eye"),
        new Node("enter_the_end", 0, 8, 6, "follow_ender_eye", "end_stone", "Конец?", "Пройдите через портал в Энд", 0, false, 0, "story/enter_the_end"),
        new Node("obtain_armor", 0, 4, 8, "smelt_iron", "iron_chestplate", "Дресс-код", "Получите любую часть железной брони", 0, false, 0, "story/obtain_armor"),
        new Node("deflect_arrow", 0, 5, 8, "obtain_armor", "shield", "Не дождётесь!", "Заблокируйте стрелу щитом", 0, false, 0, "story/deflect_arrow"),
        new Node("nether_root", 1, 0, 10, null, "red_nether_bricks", "Незер", "Пройдите в Незер", 0, false, 0, "nether/root"),
        new Node("distract_piglin", 1, 1, 0, "nether_root", "gold_ingot", "Бранзулетка!", "Отвлеките агрессивного пиглина золотом", 0, false, 0, "nether/distract_piglin"),
        new Node("fast_travel", 1, 1, 2, "nether_root", "map", "Кротовая нора", "Сократите путь через Незер на 7000 блоков Верхнего мира", 2, false, 100, "nether/fast_travel"),
        new Node("find_bastion", 1, 1, 4, "nether_root", "polished_blackstone_bricks", "Наф-Наф тут больше не живёт", "Войдите в развалины бастиона", 0, false, 0, "nether/find_bastion"),
        new Node("loot_bastion", 1, 2, 4, "find_bastion", "chest", "Было ваше — стало наше!", "Откройте сундук с добычей в бастионе", 0, false, 0, "nether/loot_bastion"),
        new Node("find_fortress", 1, 1, 7, "nether_root", "nether_bricks", "Чертоги страха", "Отыщите крепость Незера", 0, false, 0, "nether/find_fortress"),
        new Node("get_wither_skull", 1, 2, 6, "find_fortress", "wither_skeleton_skull", "Бедный Йорик!", "Получите череп визер-скелета", 0, false, 0, "nether/get_wither_skull"),
        new Node("summon_wither", 1, 3, 6, "get_wither_skull", "nether_star", "Чудо-юдо", "Создайте иссушителя", 0, false, 0, "nether/summon_wither"),
        new Node("create_beacon", 1, 4, 6, "summon_wither", "beacon", "Желанный свет", "Активируйте маяк на пирамиде", 0, false, 0, "nether/create_beacon"),
        new Node("create_full_beacon", 1, 5, 6, "create_beacon", "beacon", "Маяковский", "Установите маяк на пирамиде из четырёх ярусов", 1, false, 0, "nether/create_full_beacon"),
        new Node("obtain_blaze_rod", 1, 2, 8, "find_fortress", "blaze_rod", "В полымя", "Заполучите огненный стержень", 0, false, 0, "nether/obtain_blaze_rod"),
        new Node("brew_potion", 1, 3, 8, "obtain_blaze_rod", "potion", "Местный зельевар", "Заберите готовое зелье из зельеварки", 0, false, 0, "nether/brew_potion"),
        new Node("all_potions", 1, 4, 8, "brew_potion", "milk_bucket", "Энергетический коктейль", "Получите одновременно 17 эффектов зелий", 2, false, 100, "nether/all_potions"),
        new Node("all_effects", 1, 5, 8, "all_potions", "bucket", "Невозможное возможно!", "Соберите одновременно 33 эффекта", 2, true, 1000, "nether/all_effects"),
        new Node("obtain_ancient_debris", 1, 1, 11, "nether_root", "ancient_debris", "Осколки прошлого", "Добудьте древние обломки", 0, false, 0, "nether/obtain_ancient_debris"),
        new Node("netherite_armor", 1, 2, 10, "obtain_ancient_debris", "netherite_chestplate", "Ладные доспехи", "Соберите полный комплект незеритовой брони", 2, false, 100, "nether/netherite_armor"),
        new Node("use_lodestone", 1, 2, 12, "obtain_ancient_debris", "lodestone", "Путеводный камень", "Привяжите компас к магнетиту", 0, false, 0, "nether/use_lodestone"),
        new Node("obtain_crying_obsidian", 1, 1, 14, "nether_root", "crying_obsidian", "Обсидиановы слёзы", "Получите плачущий обсидиан", 0, false, 0, "nether/obtain_crying_obsidian"),
        new Node("charge_respawn_anchor", 1, 2, 14, "obtain_crying_obsidian", "respawn_anchor", "Ларец Кощея", "Заполните якорь возрождения четырьмя зарядами", 0, false, 0, "nether/charge_respawn_anchor"),
        new Node("return_to_sender", 1, 1, 16, "nether_root", "fire_charge", "Вернуть отправителю", "Убейте гаста его отражённым огненным шаром", 2, false, 50, "nether/return_to_sender"),
        new Node("uneasy_alliance", 1, 2, 16, "return_to_sender", "ghast_tear", "Война миров", "Переместите гаста в Верхний мир и убейте его там", 2, false, 100, "nether/uneasy_alliance"),
        new Node("ride_strider", 1, 1, 19, "nether_root", "warped_fungus_on_a_stick", "Ты неси по лаве меня", "Управляйте лавомеркой с помощью удочки с искажённым грибком", 0, false, 0, "nether/ride_strider"),
        new Node("explore_nether", 1, 2, 18, "ride_strider", "netherite_boots", "Горящий тур", "Посетите пять биомов Незера", 2, false, 500, "nether/explore_nether"),
        new Node("ride_strider_in_overworld_lava", 1, 2, 20, "ride_strider", "warped_fungus_on_a_stick", "Совсем как дома", "Проедьте на лавомерке 50 блоков по лаве Верхнего мира", 0, false, 0, "nether/ride_strider_in_overworld_lava"),
        new Node("adventure_root", 2, 0, 29, null, "map", "Приключения", "Убейте существо или погибните от его атаки", 0, false, 0, "adventure/root"),
        new Node("avoid_vibration", 2, 1, 0, "adventure_root", "sculk_sensor", "мыш (кродеться)", "Прокрадитесь рядом со скалк-сенсором, не вызвав вибрацию", 0, false, 0, "adventure/avoid_vibration"),
        new Node("brush_armadillo", 2, 1, 2, "adventure_root", "armadillo_scute", "Ласковый и беззащитный зверь", "Почистите броненосца кистью", 0, false, 0, "adventure/brush_armadillo"),
        new Node("crafters_crafting_crafters", 2, 1, 4, "adventure_root", "crafter", "До чего дошёл прогресс", "Изготовьте сборщик с помощью другого сборщика", 0, false, 0, "adventure/crafters_crafting_crafters"),
        new Node("fall_from_world_height", 2, 1, 6, "adventure_root", "water_bucket", "Пещеры и скалы", "Упадите с Y 319 до Y −59 или ниже и выживите", 0, false, 0, "adventure/fall_from_world_height"),
        new Node("honey_block_slide", 2, 1, 8, "adventure_root", "honey_block", "Замёдленное падение", "Замедлите падение, скользя по стене из мёда", 0, false, 0, "adventure/honey_block_slide"),
        new Node("kill_a_mob", 2, 1, 15, "adventure_root", "iron_sword", "Охотник на монстров", "Убейте одного из 36 видов монстров", 0, false, 0, "adventure/kill_a_mob"),
        new Node("kill_all_mobs", 2, 2, 10, "kill_a_mob", "diamond_sword", "Зверобой", "Победите все 36 видов монстров", 2, false, 100, "adventure/kill_all_mobs"),
        new Node("kill_mob_near_sculk_catalyst", 2, 2, 12, "kill_a_mob", "sculk_catalyst", "Оно живое", "Убейте моба у скалкового катализатора", 2, false, 0, "adventure/kill_mob_near_sculk_catalyst"),
        new Node("shoot_arrow", 2, 2, 15, "kill_a_mob", "bow", "Точно в цель", "Попадите стрелой в существо", 0, false, 0, "adventure/shoot_arrow"),
        new Node("bullseye", 2, 3, 14, "shoot_arrow", "target", "В яблочко!", "Попадите в центр мишени с 30 блоков или дальше", 2, false, 50, "adventure/bullseye"),
        new Node("sniper_duel", 2, 3, 16, "shoot_arrow", "arrow", "Снайперская дуэль", "Убейте скелета снарядом с расстояния от 50 блоков", 2, false, 50, "adventure/sniper_duel"),
        new Node("throw_trident", 2, 2, 18, "kill_a_mob", "trident", "Попасть впросак", "Попадите брошенным трезубцем в существо", 0, false, 0, "adventure/throw_trident"),
        new Node("very_very_frightening", 2, 3, 18, "throw_trident", "trident", "Грянул майский гром", "Поразите жителя молнией с помощью трезубца", 0, false, 0, "adventure/very_very_frightening"),
        new Node("totem_of_undying", 2, 2, 20, "kill_a_mob", "totem_of_undying", "Свет в конце тоннеля", "Спаситесь от гибели благодаря тотему бессмертия", 1, false, 0, "adventure/totem_of_undying"),
        new Node("lightning_rod_with_villager_no_fire", 2, 1, 22, "adventure_root", "lightning_rod", "Куда молния бьёт дважды", "Отведите молнию громоотводом рядом с жителем без пожара", 0, false, 0, "adventure/lightning_rod_with_villager_no_fire"),
        new Node("minecraft_trials_edition", 2, 1, 28, "adventure_root", "chiseled_tuff", "Minecraft: пробное издание", "Найдите камеру испытаний", 0, false, 0, "adventure/minecraft_trials_edition"),
        new Node("blowback", 2, 2, 24, "minecraft_trials_edition", "wind_charge", "Не дуйся", "Победите вихря отражённым зарядом ветра", 2, false, 40, "adventure/blowback"),
        new Node("lighten_up", 2, 2, 26, "minecraft_trials_edition", "copper_bulb", "Лампа Аладдина", "Очистите топором горящую окисленную медную лампу", 0, false, 0, "adventure/lighten_up"),
        new Node("overoverkill", 2, 2, 28, "minecraft_trials_edition", "mace", "Есть пробитие!", "Нанесите не менее 100 единиц урона одним ударом булавы", 2, false, 50, "adventure/overoverkill"),
        new Node("under_lock_and_key", 2, 2, 30, "minecraft_trials_edition", "trial_key", "Золотой ключик", "Откройте хранилище ключом испытаний", 0, false, 0, "adventure/under_lock_and_key"),
        new Node("revaulting", 2, 3, 30, "under_lock_and_key", "ominous_trial_key", "Непросто ларчик открывался", "Откройте зловещее хранилище зловещим ключом", 1, false, 0, "adventure/revaulting"),
        new Node("who_needs_rockets", 2, 2, 32, "minecraft_trials_edition", "wind_charge", "Верхом на ветре", "Поднимитесь хотя бы на 7 блоков с помощью заряда ветра", 0, false, 0, "adventure/who_needs_rockets"),
        new Node("ol_betsy", 2, 1, 36, "adventure_root", "crossbow", "Самострел", "Выстрелите из арбалета", 0, false, 0, "adventure/ol_betsy"),
        new Node("arbalistic", 2, 2, 34, "ol_betsy", "crossbow", "Арбаллистика", "Убейте одной стрелой арбалета пять разных видов мобов", 2, true, 85, "adventure/arbalistic"),
        new Node("two_birds_one_arrow", 2, 2, 36, "ol_betsy", "crossbow", "Двух птиц одним выстрелом", "Одной стрелой арбалета убейте двух фантомов", 2, false, 65, "adventure/two_birds_one_arrow"),
        new Node("whos_the_pillager_now", 2, 2, 38, "ol_betsy", "crossbow", "И кто тут теперь разбойник?", "Убейте разбойника из арбалета", 0, false, 0, "adventure/whos_the_pillager_now"),
        new Node("read_power_of_chiseled_bookshelf", 2, 1, 40, "adventure_root", "chiseled_bookshelf", "Знание — сила", "Подключите компаратор к резной книжной полке", 0, false, 0, "adventure/read_power_of_chiseled_bookshelf"),
        new Node("salvage_sherd", 2, 1, 42, "adventure_root", "brush", "Крупицы истории", "Найдите глиняный черепок при раскопках", 0, false, 0, "adventure/salvage_sherd"),
        new Node("craft_decorated_pot_using_only_sherds", 2, 2, 42, "salvage_sherd", "decorated_pot", "Эпоха возрождения", "Сложите горшок из четырёх черепков без кирпичей", 0, false, 0, "adventure/craft_decorated_pot_using_only_sherds"),
        new Node("sleep_in_bed", 2, 1, 46, "adventure_root", "red_bed", "Спи, моя радость, усни", "Лягте спать в кровать", 0, false, 0, "adventure/sleep_in_bed"),
        new Node("adventuring_time", 2, 2, 44, "sleep_in_bed", "diamond_boots", "Время приключений", "Посетите все 47 доступных биомов Верхнего мира", 2, false, 500, "adventure/adventuring_time"),
        new Node("play_jukebox_in_meadows", 2, 2, 46, "sleep_in_bed", "jukebox", "Играй, гармония!", "Включите пластинку в проигрывателе на лугу", 0, false, 0, "adventure/play_jukebox_in_meadows"),
        new Node("walk_on_powder_snow_with_leather_boots", 2, 2, 48, "sleep_in_bed", "leather_boots", "Прыткий как заяц", "Пройдите по рыхлому снегу в кожаных ботинках", 0, false, 0, "adventure/walk_on_powder_snow_with_leather_boots"),
        new Node("spyglass_at_parrot", 2, 1, 50, "adventure_root", "spyglass", "Это птица?", "Рассмотрите попугая через подзорную трубу", 0, false, 0, "adventure/spyglass_at_parrot"),
        new Node("spyglass_at_ghast", 2, 2, 50, "spyglass_at_parrot", "spyglass", "Это аэростат?", "Посмотрите в подзорную трубу на гаста", 0, false, 0, "adventure/spyglass_at_ghast"),
        new Node("spyglass_at_dragon", 2, 3, 50, "spyglass_at_ghast", "spyglass", "Это самолёт?", "Разглядите дракона Энда через подзорную трубу", 0, false, 0, "adventure/spyglass_at_dragon"),
        new Node("trade", 2, 1, 53, "adventure_root", "emerald", "Не отходя от кассы!", "Заключите сделку с жителем", 0, false, 0, "adventure/trade"),
        new Node("summon_iron_golem", 2, 2, 52, "trade", "carved_pumpkin", "Три закона големотехники", "Создайте железного голема", 1, false, 0, "adventure/summon_iron_golem"),
        new Node("trade_at_world_height", 2, 2, 54, "trade", "emerald", "Звёздный торговец", "Поторгуйте с жителем на высоте Y 319 или выше", 0, false, 0, "adventure/trade_at_world_height"),
        new Node("trim_with_any_armor_pattern", 2, 1, 56, "adventure_root", "dune_armor_trim_smithing_template", "С чистого литья", "Украсьте броню кузнечным шаблоном", 0, false, 0, "adventure/trim_with_any_armor_pattern"),
        new Node("trim_with_all_exclusive_armor_patterns", 2, 2, 56, "trim_with_any_armor_pattern", "silence_armor_trim_smithing_template", "Кузнец своего стиля", "Примените узоры «Ребро», «Тишина», «Рыло», «Шпиль», «Прилив», «Вредина», «Хранитель» и «Следопыт»", 2, false, 150, "adventure/trim_with_all_exclusive_armor_patterns"),
        new Node("voluntary_exile", 2, 1, 58, "adventure_root", "white_banner", "Добровольное изгнание", "Победите капитана разбойников вне набега", 0, true, 0, "adventure/voluntary_exile"),
        new Node("hero_of_the_village", 2, 2, 58, "voluntary_exile", "white_banner", "Герой деревни", "Защитите деревню от набега", 2, true, 100, "adventure/hero_of_the_village"),
        new Node("husbandry_root", 3, 0, 13, null, "hay_block", "Сельское хозяйство", "Съешьте что-нибудь или выпейте напиток", 0, false, 0, "husbandry/root"),
        new Node("allay_deliver_item_to_player", 3, 1, 0, "husbandry_root", "cookie", "Просто так!", "Получите от тихони принесённый предмет", 0, true, 0, "husbandry/allay_deliver_item_to_player"),
        new Node("allay_deliver_cake_to_note_block", 3, 2, 0, "allay_deliver_item_to_player", "note_block", "Только раз в году!", "Попросите тихоню доставить торт к нотному блоку", 0, true, 0, "husbandry/allay_deliver_cake_to_note_block"),
        new Node("breed_an_animal", 3, 1, 2, "husbandry_root", "wheat", "Романтический ужин", "Получите потомство у пары животных", 0, false, 0, "husbandry/breed_an_animal"),
        new Node("bred_all_animals", 3, 2, 2, "breed_an_animal", "golden_carrot", "Счастливый фермер", "Получите потомство всех разводимых животных", 2, false, 100, "husbandry/bred_all_animals"),
        new Node("fishy_business", 3, 1, 4, "husbandry_root", "fishing_rod", "На крючке", "Поймайте рыбу на удочку", 0, false, 0, "husbandry/fishy_business"),
        new Node("tactical_fishing", 3, 2, 4, "fishy_business", "pufferfish_bucket", "Рыбацкая хитрость", "Поймайте рыбу ведром с водой", 0, false, 0, "husbandry/tactical_fishing"),
        new Node("axolotl_in_a_bucket", 3, 3, 4, "tactical_fishing", "axolotl_bucket", "Ласковый и нежный зверь", "Поймайте аксолотля в ведро с водой", 0, false, 0, "husbandry/axolotl_in_a_bucket"),
        new Node("kill_axolotl_target", 3, 4, 4, "axolotl_in_a_bucket", "tropical_fish_bucket", "Дружба — это чудо!", "Помогите аксолотлю победить его противника", 0, false, 0, "husbandry/kill_axolotl_target"),
        new Node("make_a_sign_glow", 3, 1, 6, "husbandry_root", "glow_ink_sac", "Чтенье — свет!", "Нанесите светящиеся чернила на табличку", 0, false, 0, "husbandry/make_a_sign_glow"),
        new Node("obtain_sniffer_egg", 3, 1, 8, "husbandry_root", "sniffer_egg", "Легенда о нюхозавре", "Найдите яйцо нюхача", 0, true, 0, "husbandry/obtain_sniffer_egg"),
        new Node("feed_snifflet", 3, 2, 8, "obtain_sniffer_egg", "torchflower_seeds", "Нос не дорос", "Дайте семена факельника нюхачу в первую минуту его жизни", 0, true, 0, "husbandry/feed_snifflet"),
        new Node("plant_any_sniffer_seed", 3, 3, 8, "feed_snifflet", "pitcher_pod", "Палеоботаника", "Посадите семена факельника или стручок кувшинницы", 0, true, 0, "husbandry/plant_any_sniffer_seed"),
        new Node("plant_seed", 3, 1, 11, "husbandry_root", "wheat", "Поле чудес", "Посадите семена сельскохозяйственной культуры", 0, false, 0, "husbandry/plant_seed"),
        new Node("balanced_diet", 3, 2, 10, "plant_seed", "apple", "Робин-Бобин", "Попробуйте все 40 видов еды", 2, false, 100, "husbandry/balanced_diet"),
        new Node("obtain_netherite_hoe", 3, 2, 12, "plant_seed", "netherite_hoe", "Заявка на победу", "Получите незеритовую мотыгу", 2, false, 100, "husbandry/obtain_netherite_hoe"),
        new Node("ride_a_boat_with_a_goat", 3, 1, 14, "husbandry_root", "oak_boat", "Волк, коза и капуста", "Прокатитесь в одной лодке с козой", 0, false, 0, "husbandry/ride_a_boat_with_a_goat"),
        new Node("safely_harvest_honey", 3, 1, 16, "husbandry_root", "honey_bottle", "Пора подкрепиться", "Соберите бутылочку мёда, успокоив пчёл дымом костра", 0, false, 0, "husbandry/safely_harvest_honey"),
        new Node("wax_on", 3, 2, 16, "safely_harvest_honey", "honeycomb", "Навести воск", "Покройте медь пчелиными сотами", 0, false, 0, "husbandry/wax_on"),
        new Node("wax_off", 3, 3, 16, "wax_on", "stone_axe", "Убрать воск", "Удалите воск с медного блока топором", 0, false, 0, "husbandry/wax_off"),
        new Node("silk_touch_nest", 3, 1, 18, "husbandry_root", "bee_nest", "Полосатый груз", "Добудьте гнездо Шёлковым касанием, когда рядом три пчелы", 0, false, 0, "husbandry/silk_touch_nest"),
        new Node("tadpole_in_a_bucket", 3, 1, 20, "husbandry_root", "tadpole_bucket", "Почётный пассажир", "Зачерпните головастика ведром с водой", 0, false, 0, "husbandry/tadpole_in_a_bucket"),
        new Node("leash_all_frog_variants", 3, 2, 20, "tadpole_in_a_bucket", "lead", "Кто шагает дружно в ряд?", "Возьмите на поводок лягушек всех трёх окрасов", 0, false, 0, "husbandry/leash_all_frog_variants"),
        new Node("froglights", 3, 3, 20, "leash_all_frog_variants", "verdant_froglight", "Перекрёсток семи болот", "Соберите все три цвета квампы", 2, false, 0, "husbandry/froglights"),
        new Node("tame_an_animal", 3, 1, 25, "husbandry_root", "lead", "Друг человека", "Приручите животное", 0, false, 0, "husbandry/tame_an_animal"),
        new Node("complete_catalogue", 3, 2, 22, "tame_an_animal", "cod", "Полный котолог", "Приручите кошек всех 11 окрасов", 2, false, 50, "husbandry/complete_catalogue"),
        new Node("remove_wolf_armor", 3, 2, 24, "tame_an_animal", "shears", "И овцы сыты, и волки целы", "Снимите с волка броню ножницами", 0, false, 0, "husbandry/remove_wolf_armor"),
        new Node("repair_wolf_armor", 3, 2, 26, "tame_an_animal", "wolf_armor", "Как новенький", "Почините надетую волчью броню щитком броненосца", 0, false, 0, "husbandry/repair_wolf_armor"),
        new Node("whole_pack", 3, 2, 28, "tame_an_animal", "bone", "Барбоскины", "Приручите волков всех девяти окрасов", 2, false, 50, "husbandry/whole_pack"),
        new Node("end_root", 4, 0, 4, null, "end_stone", "Энд", "Войдите в Энд", 0, false, 0, "end/root"),
        new Node("kill_dragon", 4, 1, 4, "end_root", "dragon_head", "Освободите Энд", "Победите дракона Энда", 0, false, 0, "end/kill_dragon"),
        new Node("dragon_breath", 4, 2, 0, "kill_dragon", "dragon_breath", "Освежи дыхание", "Соберите дыхание дракона в бутылочку", 1, false, 0, "end/dragon_breath"),
        new Node("dragon_egg", 4, 2, 2, "kill_dragon", "dragon_egg", "Новое поколение", "Получите яйцо дракона", 1, false, 0, "end/dragon_egg"),
        new Node("enter_end_gateway", 4, 2, 5, "kill_dragon", "ender_pearl", "Идеальный побег", "Пройдите через врата Энда", 0, false, 0, "end/enter_end_gateway"),
        new Node("find_end_city", 4, 3, 5, "enter_end_gateway", "purpur_block", "Будь как дома, путник", "Доберитесь до города Энда", 0, false, 0, "end/find_end_city"),
        new Node("elytra", 4, 4, 4, "find_end_city", "elytra", "Где твои крылья?", "Найдите и заберите элитры", 1, false, 0, "end/elytra"),
        new Node("levitate", 4, 4, 6, "find_end_city", "shulker_shell", "Прекрасный вид!", "Поднимитесь на 50 блоков за одну левитацию", 2, false, 50, "end/levitate"),
        new Node("respawn_dragon", 4, 2, 8, "kill_dragon", "end_crystal", "Дежавю", "Воскресите дракона кристаллами Энда", 1, false, 0, "end/respawn_dragon"),
    };
    static { for (Node node : ALL) { BY_ID.put(node.id, node); BY_ID.put(node.path, node); } }
}
