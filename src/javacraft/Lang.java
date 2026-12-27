package javacraft;

import java.util.HashMap;

/**
 * 12-language localization system (Russian, English, Ukrainian, Belarusian,
 * German, French, Spanish, Italian, Portuguese, Polish, Turkish, Dutch).
 */
public final class Lang {
    public static final String[] NAMES = {
            "Русский (Россия)",
            "English (US)",
            "Українська (Україна)",
            "Беларуская (Беларусь)",
            "Deutsch (Deutschland)",
            "Français (France)",
            "Español (España)",
            "Italiano (Italia)",
            "Português (Brasil)",
            "Polski (Polska)",
            "Türkçe (Türkiye)",
            "Nederlands (Nederland)"
    };

    private static final HashMap<String, String[]> MAP = new HashMap<>();

    private static void add(String k, String ru, String en, String uk, String be, String de, String fr,
                            String es, String it, String pt, String pl, String tr, String nl) {
        MAP.put(k, new String[]{ru, en, uk, be, de, fr, es, it, pt, pl, tr, nl});
    }

    static {
        add("singleplayer",
                "Одиночная игра", "Singleplayer", "Одиночна гра", "Адзіночная гульня",
                "Einzelspieler", "Solo", "Un jugador", "Giocatore singolo",
                "Um jogador", "Gra jednoosobowa", "Tek Oyunculu", "Singleplayer");
        add("quick_survival",
                "Быстрый старт (Выживание)", "Quick Play (Survival)", "Швидкий старт (Виживання)", "Хуткі старт (Выжыванне)",
                "Schnellstart (Überleben)", "Partie rapide (Survie)", "Inicio rápido (Supervivencia)", "Avvio rapido (Sopravvivenza)",
                "Jogo rápido (Sobrevivência)", "Szybki start (Przetrwanie)", "Hızlı Başlat (Hayatta Kalma)", "Snel starten (Overleven)");
        add("creative_sandbox",
                "Творческая песочница", "Creative Sandbox", "Творча пісочниця", "Творчая пясочніца",
                "Kreativ-Sandbox", "Bac à sable créatif", "Modo creativo", "Modalità creativa",
                "Modo criativo", "Piaskownica kreatywna", "Yaratıcı Mod", "Creatieve modus");
        add("options",
                "Настройки...", "Options...", "Налаштування...", "Налады...",
                "Optionen...", "Options...", "Opciones...", "Opzioni...",
                "Opções...", "Opcje...", "Ayarlar...", "Opties...");
        add("quit",
                "Выйти из игры", "Quit Game", "Вийти з гри", "Выйсці з гульні",
                "Spiel beenden", "Quitter le jeu", "Salir del juego", "Esci dal gioco",
                "Sair do jogo", "Wyjdź z gry", "Oyundan Çık", "Spel afsluiten");
        add("language",
                "Язык...", "Language...", "Мова...", "Мова...",
                "Sprache...", "Langue...", "Idioma...", "Lingua...",
                "Idioma...", "Język...", "Dil...", "Taal...");
        add("select_language",
                "Язык", "Language", "Мова", "Мова",
                "Sprache", "Langue", "Idioma", "Lingua",
                "Idioma", "Język", "Dil", "Taal");
        add("done",
                "Готово", "Done", "Готово", "Гатова",
                "Fertig", "Terminé", "Hecho", "Fatto",
                "Concluído", "Gotowe", "Tamam", "Klaar");
        add("cancel",
                "Отмена", "Cancel", "Скасувати", "Адмена",
                "Abbrechen", "Annuler", "Cancelar", "Annulla",
                "Cancelar", "Anuluj", "İptal", "Annuleren");
        add("game_menu",
                "Меню игры", "Game Menu", "Меню гри", "Меню гульні",
                "Spielmenü", "Menu du jeu", "Menú del juego", "Menu di gioco",
                "Menu do jogo", "Menu gry", "Oyun Menüsü", "Spelmenu");
        add("back_to_game",
                "Вернуться в игру", "Back to Game", "Повернутися до гри", "Вярнуцца ў гульню",
                "Zurück zum Spiel", "Reprendre la partie", "Volver al juego", "Torna al gioco",
                "Voltar ao jogo", "Wróć do gry", "Oyuna Dön", "Terug naar spel");
        add("save_world",
                "Сохранить мир", "Save World", "Зберегти світ", "Захаваць свет",
                "Welt speichern", "Sauvegarder", "Guardar mundo", "Salva mondo",
                "Salvar mundo", "Zapisz świat", "Dünyayı Kaydet", "Wereld opslaan");
        add("save_quit",
                "Сохранить и выйти в меню", "Save and Quit to Title", "Зберегти і вийти в меню", "Захаваць і выйсці ў меню",
                "Speichern & Hauptmenü", "Sauvegarder et quitter", "Guardar y salir", "Salva ed esci",
                "Salvar e sair", "Zapisz i wyjdź", "Kaydet ve Menüye Dön", "Opslaan en afsluiten");
        add("options_title",
                "Настройки", "Options", "Налаштування", "Налады",
                "Optionen", "Options", "Opciones", "Opzioni",
                "Opções", "Opcje", "Ayarlar", "Opties");
        add("music_sounds",
                "Музыка и звуки...", "Music & Sounds...", "Музика і звуки...", "Музыка і гукі...",
                "Musik & Geräusche...", "Musique et sons...", "Música y sonidos...", "Musica e suoni...",
                "Música e sons...", "Muzyka i dźwięki...", "Müzik ve Sesler...", "Muziek & Geluid...");
        add("video_settings",
                "Настройки графики...", "Video Settings...", "Налаштування графіки...", "Налады графікі...",
                "Grafikeinstellungen...", "Options graphiques...", "Gráficos...", "Impostazioni video...",
                "Gráficos...", "Ustawienia grafiki...", "Görüntü Ayarları...", "Beeldinstellingen...");
        add("controls",
                "Управление...", "Controls...", "Керування...", "Кіраванне...",
                "Steuerung...", "Contrôles...", "Controles...", "Comandi...",
                "Controles...", "Sterowanie...", "Kontroller...", "Besturing...");
        add("fov",
                "Поле зрения", "FOV", "Поле зору", "Поле зроку",
                "Sichtfeld", "Champ de vision", "Campo de visión", "Campo visivo",
                "Campo de visão", "Pole widzenia", "Görüş Alanı", "Gezichtsveld");
        add("difficulty",
                "Сложность", "Difficulty", "Складність", "Складанасць",
                "Schwierigkeit", "Difficulté", "Dificultad", "Difficoltà",
                "Dificuldade", "Poziom trudności", "Zorluk", "Moeilijkheid");
        add("dynamic_fov",
                "Динамический FOV", "Dynamic FOV", "Динамічний FOV", "Дынамічны FOV",
                "Dynamisches FOV", "FOV dynamique", "FOV dinámico", "FOV dinamico",
                "FOV dinâmico", "Dynamiczny FOV", "Dinamik FOV", "Dynamisch FOV");
        add("fov_effects",
                "Эффекты FOV", "FOV Effects", "Ефекти FOV", "Эфекты FOV",
                "FOV-Effekte", "Effets de FOV", "Efectos de FOV", "Effetti FOV",
                "Efeitos de FOV", "Efekty FOV", "FOV Efektleri", "FOV-effecten");
        add("on",
                "ВКЛ", "ON", "УВІМК", "УКЛ",
                "EIN", "OUI", "SÍ", "SÌ",
                "SIM", "WŁ.", "AÇIK", "AAN");
        add("off",
                "ВЫКЛ", "OFF", "ВИМК", "ВЫКЛ",
                "AUS", "NON", "NO", "NO",
                "NÃO", "WYŁ.", "KAPALI", "UIT");
        add("graphics",
                "Графика", "Graphics", "Графіка", "Графіка",
                "Grafik", "Graphismes", "Gráficos", "Grafica",
                "Gráficos", "Grafika", "Grafikler", "Grafisch");
        add("fancy",
                "Детально", "Fancy", "Детально", "Дэталёва",
                "Schön", "Détaillés", "Detallados", "Sofisticata",
                "Bonitos", "Szczegółowa", "Süslü", "Mooi");
        add("fast",
                "Быстро", "Fast", "Швидко", "Хутка",
                "Schnell", "Rapides", "Rápidos", "Veloce",
                "Rápidos", "Szybka", "Hızlı", "Snel");
        add("render_distance",
                "Прорисовка", "Render Distance", "Дальність", "Далёкасць",
                "Sichtweite", "Distance", "Renderizado", "Distanza",
                "Distância", "Zasięg", "Görüş Mesafesi", "Zichtbereik");
        add("smooth_light",
                "Мягкий свет", "Smooth Lighting", "М'яке світло", "Мяккае святло",
                "Weiches Licht", "Éclairage doux", "Luz suave", "Luce morbida",
                "Luz suave", "Gładkie światło", "Yumuşak Işık", "Zacht licht");
        add("max_fps",
                "Макс. FPS", "Max Framerate", "Макс. FPS", "Макс. FPS",
                "Max. FPS", "FPS max", "FPS máx.", "FPS max",
                "FPS máx.", "Maks. FPS", "Maks. FPS", "Max. FPS");
        add("unlimited",
                "Без лимита", "Unlimited", "Без ліміту", "Без ліміту",
                "Unbegrenzt", "Illimité", "Sin límite", "Illimitati",
                "Ilimitado", "Bez limitu", "Sınırsız", "Onbeperkt");
        add("gui_scale",
                "Масштаб GUI", "GUI Scale", "Масштаб GUI", "Маштаб GUI",
                "GUI-Größe", "Taille GUI", "Escala GUI", "Scala GUI",
                "Escala GUI", "Skala GUI", "Arayüz Ölçeği", "GUI-schaal");
        add("brightness",
                "Яркость", "Brightness", "Яскравість", "Яркасць",
                "Helligkeit", "Luminosité", "Brillo", "Luminosità",
                "Brilho", "Jasność", "Parlaklık", "Helderheid");
        add("clouds",
                "Облака", "Clouds", "Хмари", "Хмары",
                "Wolken", "Nuages", "Nubes", "Nuvole",
                "Nuvens", "Chmury", "Bulutlar", "Wolken");
        add("cloud_height",
                "Высота облаков", "Cloud Height", "Висота хмар", "Вышыня хмар",
                "Wolkenhöhe", "Hauteur nuages", "Altura nubes", "Altezza nuvole",
                "Altura nuvens", "Wysokość chmur", "Bulut Yüksekliği", "Wolkhoogte");
        add("particles",
                "Частицы", "Particles", "Частинки", "Часцінкі",
                "Partikel", "Particules", "Partículas", "Particelle",
                "Partículas", "Cząsteczki", "Parçacıklar", "Deeltjes");
        add("mipmaps",
                "Мипмаппинг", "Mipmap Levels", "Міпмапінг", "Міпмапінг",
                "Mipmap-Stufen", "Mipmap", "Mipmap", "Mipmap",
                "Mipmap", "Mipmapy", "Mipmap", "Mipmap");
        add("dyn_lights",
                "Динам. свет", "Dynamic Lights", "Динам. світло", "Дынам. святло",
                "Dynam. Licht", "Lum. dynamique", "Luz dinámica", "Luci dinamiche",
                "Luz dinâmica", "Dynam. światło", "Dinamik Işık", "Dynam. licht");
        add("bobbing",
                "Покачивание", "View Bobbing", "Похитування", "Пагойдванне",
                "Gehbewegung", "Mouvements", "Balanceo", "Oscillazione",
                "Movimento", "Kołysanie", "Sarsıntı", "Beweging");
        add("entity_shadows",
                "Тени сущностей", "Entity Shadows", "Тіні сутностей", "Цені істот",
                "Kreaturenschatten", "Ombres entités", "Sombras entidades", "Ombre entità",
                "Sombras entidades", "Cienie bytów", "Varlık Gölgeleri", "Schaduwen");
        add("show_hand",
                "Показывать руку", "Show Hand", "Показувати руку", "Паказваць руку",
                "Hand anzeigen", "Afficher la main", "Mostrar mano", "Mostra mano",
                "Mostrar mão", "Pokaż rękę", "Eli Göster", "Hand tonen");
        add("show_coords",
                "Координаты HUD", "Show Coords", "Координати HUD", "Каардынаты HUD",
                "Koordinaten", "Coordonnées", "Coordenadas", "Coordinate",
                "Coordenadas", "Koordynaty", "Koordinatlar", "Coördinaten");
        add("fog",
                "Туман", "Fog", "Туман", "Туман",
                "Nebel", "Brouillard", "Niebla", "Nebbia",
                "Névoa", "Mgła", "Sis", "Mist");
        add("show_fps",
                "Показывать FPS", "Show FPS", "Показувати FPS", "Паказваць FPS",
                "FPS anzeigen", "Afficher FPS", "Mostrar FPS", "Mostra FPS",
                "Mostrar FPS", "Pokaż FPS", "FPS Göster", "FPS tonen");
        add("fullscreen",
                "Полный экран", "Fullscreen", "Повний екран", "Поўны экран",
                "Vollbild", "Plein écran", "Pantalla compl.", "Schermo intero",
                "Tela cheia", "Pełny ekran", "Tam Ekran", "Volledig scherm");
        add("master_vol",
                "Общая громкость", "Master Volume", "Загальна гучність", "Агульная гучнасць",
                "Gesamtlautstärke", "Volume principal", "Volumen general", "Volume principale",
                "Volume geral", "Głośność ogólna", "Ana Ses", "Hoofdvolume");
        add("music_vol",
                "Музыка", "Music", "Музика", "Музыка",
                "Musik", "Musique", "Música", "Musica",
                "Música", "Muzyka", "Müzik", "Muziek");
        add("blocks_vol",
                "Блоки", "Blocks", "Блоки", "Блокі",
                "Blöcke", "Blocs", "Bloques", "Blocchi",
                "Blocos", "Bloki", "Bloklar", "Blokken");
        add("mobs_vol",
                "Существа", "Creatures", "Істоти", "Істоты",
                "Kreaturen", "Créatures", "Criaturas", "Creature",
                "Criaturas", "Stworzenia", "Yaratıklar", "Wezens");
        add("player_vol",
                "Игрок и UI", "Player & UI", "Гравець і UI", "Гулец і UI",
                "Spieler & UI", "Joueur & UI", "Jugador y UI", "Giocatore e UI",
                "Jogador e UI", "Gracz i UI", "Oyuncu ve UI", "Speler & UI");
        add("sensitivity",
                "Чувствительность", "Sensitivity", "Чутливість", "Адчувальнасць",
                "Empfindlichkeit", "Sensibilité", "Sensibilidad", "Sensibilità",
                "Sensibilidade", "Czułość", "Hassasiyet", "Gevoeligheid");
        add("invert_y",
                "Инверсия мыши", "Invert Mouse", "Інверсія миші", "Інверсія мышы",
                "Maus umkehren", "Inverser souris", "Invertir ratón", "Inverti mouse",
                "Inverter mouse", "Odwróć mysz", "Fareyi Ters Çevir", "Muis omkeren");
        add("auto_jump",
                "Автопрыжок", "Auto-Jump", "Автострибок", "Аўтаскачок",
                "Auto-Sprung", "Saut auto", "Salto auto", "Salto auto",
                "Pulo auto", "Autoskok", "Oto-Zıplama", "Auto-springen");
        add("toggle_sneak",
                "Красться", "Sneak", "Крастися", "Красціся",
                "Schleichen", "S'accroupir", "Agacharse", "Furtivo",
                "Agachar", "Skradanie", "Eğilme", "Sluipen");
        add("toggle_sprint",
                "Бег", "Sprint", "Біг", "Бег",
                "Sprinten", "Courir", "Correr", "Scatto",
                "Correr", "Sprint", "Koşma", "Sprinten");
        add("hold",
                "Удерж.", "Hold", "Утрим.", "Утрым.",
                "Halten", "Maint.", "Mant.", "Tieni",
                "Segurar", "Przytrzym.", "Basılı", "Houden");
        add("toggle",
                "Перекл.", "Toggle", "Перем.", "Перакл.",
                "Umsch.", "Bascule", "Alternar", "Attiva",
                "Alternar", "Przełącz", "Aç/Kapa", "Schakel");
        add("chat_opacity",
                "Прозр. чата", "Chat Opacity", "Прозор. чату", "Празр. чата",
                "Chat-Deckkraft", "Opacité chat", "Opacidad chat", "Opacità chat",
                "Opacidade chat", "Przezroc. czatu", "Sohbet Opaklığı", "Chat-dekking");
        add("you_died",
                "Вы погибли!", "You Died!", "Ви загинули!", "Вы загінулі!",
                "Du bist gestorben!", "Vous êtes mort !", "¡Has muerto!", "Sei morto!",
                "Você morreu!", "Nie żyjesz!", "Öldün!", "Je bent dood!");
        add("respawn",
                "Возродиться", "Respawn", "Відродитися", "Адрадзіцца",
                "Wiederbeleben", "Réapparaître", "Reaparecer", "Rinasci",
                "Renascer", "Odrodzenie", "Yeniden Doğ", "Opnieuw spawnen");
        add("title_screen",
                "Главное меню", "Title Screen", "Головне меню", "Галоўнае меню",
                "Hauptmenü", "Menu principal", "Menú principal", "Menu principale",
                "Menu principal", "Menu główne", "Ana Menü", "Hoofdmenu");
        add("select_world",
                "Выбор мира", "Select World", "Вибір світу", "Выбар свету",
                "Welt auswählen", "Sélectionner un monde", "Seleccionar mundo", "Seleziona mondo",
                "Selecionar mundo", "Wybierz świat", "Dünya Seç", "Wereld kiezen");
        add("play_selected",
                "Играть в выбранном мире", "Play Selected World", "Грати в обраному світі", "Гуляць у абраным свеце",
                "Ausgewählte Welt spielen", "Jouer dans ce monde", "Jugar mundo", "Gioca mondo",
                "Jogar mundo", "Graj w wybranym świecie", "Seçili Dünyayı Oyna", "Speel wereld");
        add("create_world",
                "Создать новый мир", "Create New World", "Створити новий світ", "Стварыць новы свет",
                "Neue Welt erstellen", "Créer un monde", "Crear mundo", "Crea mondo",
                "Criar mundo", "Stwórz świat", "Yeni Dünya Oluştur", "Nieuwe wereld");
        add("delete",
                "Удалить", "Delete", "Видалити", "Выдаліць",
                "Löschen", "Supprimer", "Eliminar", "Elimina",
                "Excluir", "Usuń", "Sil", "Verwijderen");
        add("crafting",
                "Крафт", "Crafting", "Крафт", "Крафт",
                "Handwerk", "Fabrication", "Fabricación", "Fabbricazione",
                "Fabricação", "Wytwarzanie", "Üretim", "Vervaardigen");
        add("inventory",
                "Инвентарь", "Inventory", "Інвентар", "Інвентар",
                "Inventar", "Inventaire", "Inventario", "Inventario",
                "Inventário", "Ekwipunek", "Envanter", "Inventaris");
        add("chest",
                "Сундук", "Chest", "Скриня", "Куфар",
                "Truhe", "Coffre", "Cofre", "Baule",
                "Baú", "Skrzynia", "Sandık", "Kist");
        add("furnace",
                "Печь", "Furnace", "Піч", "Печ",
                "Ofen", "Fourneau", "Horno", "Fornace",
                "Fornalha", "Piec", "Fırın", "Oven");
        add("workbench",
                "Верстак", "Crafting Table", "Верстак", "Варштат",
                "Werkbank", "Établi", "Mesa de trabajo", "Banco da lavoro",
                "Bancada", "Stół rzemieślniczy", "Çalışma Masası", "Werkbank");
        add("survival",
                "Выживание", "Survival", "Виживання", "Выжыванне",
                "Überleben", "Survie", "Supervivencia", "Sopravvivenza",
                "Sobrevivência", "Przetrwanie", "Hayatta Kalma", "Overleven");
        add("creative",
                "Творческий", "Creative", "Творчий", "Творчы",
                "Kreativ", "Créatif", "Creativo", "Creativa",
                "Criativo", "Kreatywny", "Yaratıcı", "Creatief");
        add("hardcore",
                "Хардкор", "Hardcore", "Хардкор", "Хардкор",
                "Hardcore", "Hardcore", "Extremo", "Estrema",
                "Hardcore", "Hardcore", "Zorlayıcı", "Hardcore");
        add("multiplayer",
                "Сетевая игра", "Multiplayer", "Мережева гра", "Сеткавая гульня",
                "Mehrspieler", "Multijoueur", "Multijugador", "Multigiocatore",
                "Multijogador", "Gra wieloosobowa", "Çok Oyunculu", "Multiplayer");
        add("realms",
                "JavaCraft Realms", "JavaCraft Realms", "JavaCraft Realms", "JavaCraft Realms",
                "JavaCraft Realms", "JavaCraft Realms", "JavaCraft Realms", "JavaCraft Realms",
                "JavaCraft Realms", "JavaCraft Realms", "JavaCraft Realms", "JavaCraft Realms");
        add("ui_transitions",
                "Переходы", "Transitions", "Переходи", "Пераходы",
                "Übergänge", "Transitions", "Transiciones", "Transizioni",
                "Transições", "Przejścia", "Geçişler", "Overgangen");
        add("accessibility",
                "Специальные возможности...", "Accessibility Settings...", "Спеціальні можливості...", "Спецыяльныя магчымасці...",
                "Barrierefreiheit...", "Accessibilité...", "Accesibilidad...", "Accessibilità...",
                "Acessibilidade...", "Dostępność...", "Erişilebilirlik...", "Toegankelijkheid...");
        add("advancements",
                "Достижения", "Advancements", "Досягнення", "Дасягненні",
                "Fortschritte", "Progrès", "Progresos", "Progressi",
                "Progressos", "Postępy", "Gelişmeler", "Vooruitgang");
        add("statistics",
                "Статистика", "Statistics", "Статистика", "Статыстыка",
                "Statistiken", "Statistiques", "Estadísticas", "Statistiche",
                "Estatísticas", "Statystyki", "İstatistikler", "Statistieken");
        add("open_to_lan",
                "Открыть для сети", "Open to LAN", "Відкрити для мережі", "Адкрыць для сеткі",
                "Im LAN öffnen", "Ouvrir au LAN", "Abrir en LAN", "Apri alla LAN",
                "Abrir para LAN", "Udostępnij w LAN", "Yerel Ağda Paylaş", "Openstellen voor LAN");
        add("skin_custom",
                "Настройка скина...", "Skin Customization...", "Налаштування скіна...", "Налада скіна...",
                "Skin-Anpassung...", "Personnalisation du skin...", "Personalizar aspecto...", "Personalizzazione skin...",
                "Personalização de skin...", "Personalizacja skórki...", "Görünüş...", "Skin aanpassen...");
        add("chat_settings",
                "Настройки чата...", "Chat Settings...", "Налаштування чату...", "Налады чата...",
                "Chateinstellungen...", "Options de discussion...", "Ajustes del chat...", "Impostazioni chat...",
                "Configurações de chat...", "Ustawienia czatu...", "Sohbet Ayarları...", "Chatinstellingen...");
        add("resource_packs",
                "Наборы ресурсов...", "Resource Packs...", "Набори ресурсів...", "Наборы рэсурсаў...",
                "Ressourcenpakete...", "Packs de ressources...", "Paquetes de recursos...", "Pacchetti di risorse...",
                "Pacotes de recursos...", "Paczki zasobów...", "Kaynak Paketleri...", "Bronpakketten...");
        add("credits_attr",
                "Авторские права и титры...", "Credits & Attribution...", "Автори та титри...", "Аўтары і тытры...",
                "Credits & Danksagung...", "Crédits et mentions...", "Créditos y atribuciones...", "Riconoscimenti...",
                "Créditos e atribuições...", "Autorzy i źródła...", "Katkıda Bulunanlar...", "Credits en vermelding...");
        add("mouse_settings",
                "Настройки мыши...", "Mouse Settings...", "Налаштування миші...", "Налады мышы...",
                "Mauseinstellungen...", "Paramètres souris...", "Opciones del ratón...", "Impostazioni mouse...",
                "Configurações do mouse...", "Ustawienia myszy...", "Fare Ayarları...", "Muisinstellingen...");
        add("key_binds",
                "Назначение клавиш...", "Key Binds...", "Призначення клавіш...", "Прызначэнне клавіш...",
                "Tastenbelegung...", "Touches...", "Asignación de teclas...", "Comandi da tastiera...",
                "Atalhos de teclado...", "Przypisanie klawiszy...", "Tuş Atamaları...", "Toetsbindingen...");
        add("sim_distance",
                "Симуляция", "Simulation Distance", "Симуляція", "Сімуляцыя",
                "Simulationsdistanz", "Distance de simulation", "Simulación", "Distanza simulazione",
                "Simulação", "Zasięg symulacji", "Simülasyon Mesafesi", "Simulatiebereik");
        add("subtitles",
                "Субтитры", "Show Subtitles", "Субтитри", "Субтытры",
                "Untertitel", "Sous-titres", "Subtítulos", "Sottotitoli",
                "Legendas", "Napisy", "Altyazılar", "Ondertitels");
    }

    public static String t(String key) {
        String[] arr = MAP.get(key);
        if (arr == null) return key;
        int idx = Math.max(0, Math.min(arr.length - 1, Settings.language));
        return arr[idx];
    }

    public static String onOff(boolean v) {
        return t(v ? "on" : "off");
    }
}
