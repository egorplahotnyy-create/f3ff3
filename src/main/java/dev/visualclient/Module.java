package dev.visualclient;

import org.lwjgl.glfw.GLFW;

/** Одна функция клиента. x/y нужны только элементам HUD. */
public enum Module {
    WATERMARK("Watermark", "Название клиента на экране", Category.HUD, true, 4, 4),
    FPS("FPS", "Счётчик кадров", Category.HUD, false, 4, 18),
    PING("Ping", "Задержка до сервера", Category.HUD, false, 4, 32),
    COORDS("Coords", "Ваши координаты", Category.HUD, false, 4, 46),
    DIRECTION("Direction", "Куда вы смотрите", Category.HUD, false, 4, 60),
    CLOCK("Clock", "Реальное время", Category.HUD, false, 4, 74),
    CPS("CPS", "Клики в секунду (ЛКМ | ПКМ)", Category.HUD, false, 4, 88),
    KEYSTROKES("Keystrokes", "Нажатые клавиши движения", Category.HUD, true, 4, 106),
    GPS("GPS", "Стрелка над прицелом и метры до метки (.gps x z)", Category.HUD, true, 4, 200),
    ARMOR("Armor", "Броня и предмет в руке", Category.HUD, true, 4, 180),
    TARGET_HUD("TargetHUD", "Карточка цели под прицелом, 3 стиля. ПКМ: сменить стиль", Category.HUD, true, 240, 120),
    POTIONS("Potions", "Активные эффекты", Category.HUD, true, 100, 4),
    STAFF_LIST("StaffList", "Админы и модеры в сети: по рангу в табе и по .staff add", Category.HUD, true, 4, 230),
    KEY_BINDS("KeyBinds", "Окно со всеми биндами и их состоянием (ON/OFF)", Category.HUD, true, 74, 106),
    SERVER_IP("ServerIP", "IP адрес сервера отдельным окном", Category.HUD, true, 4, 146),

    ESP("ESP", "Ник, донат (префикс) и броня над игроками. Размер: ПКМ +, СКМ -, колесо над карточкой", Category.VISUAL, false),
    ACCESSORIES("Accessories", "Крылья, меч, тотем и броня. ПКМ: выбор с картинками", Category.VISUAL, false),
    HELIX("Helix", "Двойная переливающаяся спираль вокруг вас (видно в F5)", Category.VISUAL, false),
    GALAXY("Galaxy", "Вращающаяся галактика под ногами (видно в F5)", Category.VISUAL, false),
    ORBIT("Orbit", "Три светящиеся сферы на орбите (видно в F5)", Category.VISUAL, false),
    TARGET_ESP("TargetESP", "Метка на цели: призраки, квадрат или круг. Цвет по здоровью. ПКМ: стиль", Category.VISUAL, true),
    CONSTELLATION("Constellation", "Ваши удары становятся звёздами, а после боя складываются в созвездие", Category.VISUAL, true),
    TARGET_RING("TargetRing", "Кольцо со следом ходит по цели под прицелом", Category.VISUAL, false),
    HIT_WAVE("HitWave", "Расходящаяся волна при ударе", Category.VISUAL, false),
    TARGET_DIAMOND("TargetDiamond", "После удара на цели крутится ромбик", Category.VISUAL, false),
    TARGET_WIND("TargetWind", "После удара вокруг цели вращается ветер", Category.VISUAL, false),
    ZOOM("Zoom", "Плавное приближение. Бинд: держать", Category.VISUAL, true),
    FULLBRIGHT("Fullbright", "Максимальная яркость", Category.VISUAL, false),
    CROSSHAIR("Crosshair", "Свой цветной прицел", Category.VISUAL, false),
    TRAJECTORY("Trajectory", "Траектория стрел, жемчуга, зелий и др. ПКМ: режим", Category.VISUAL, true),
    SWING_ANIM("SwingAnim", "Рука меньше, 3D-вращение при ударе. ПКМ: режим, СКМ: размер", Category.VISUAL, false),
    WINTER("Winter", "Снегопад и холодный оттенок", Category.VISUAL, true),
    NO_HURT_CAM("NoShake", "Нет тряски камеры при уроне", Category.VISUAL, false),
    NO_FIRE("NoFire", "Убирает огонь с экрана", Category.VISUAL, false),
    NO_WATER("NoWater", "Убирает синюю пелену под водой", Category.VISUAL, false),
    FRIEND_GLOW("FriendGlow", "Зелёная подсветка друзей (вкладка Друзья, .wl): контур игрока с бронёй и зелёные ячейки брони в ESP", Category.VISUAL, true),
    VIEW_MODEL("ViewModel", "Положение и размер рук. Настройки: ПКМ", Category.VISUAL, false),
    HIT_FX("HitParticles", "Партиклы при ударе", Category.VISUAL, false),
    JUMP_CIRCLE("JumpCircle", "Круг из партиклов при прыжке", Category.VISUAL, false),
    TRAIL("Trail", "Шлейф за игроком (видно в F5)", Category.VISUAL, false),
    HALO("Halo", "Нимб над головой (видно в F5)", Category.VISUAL, false),
    AURA("Aura", "Партиклы кружат вокруг игрока (видно в F5)", Category.VISUAL, false),
    KILL_FX("KillEffect", "Фейерверк партиклов, когда цель погибает", Category.VISUAL, false),
    FIREFLIES("Fireflies", "Светлячки вокруг вас", Category.VISUAL, false),
    FLAME("FlameTrail", "Огненный шлейф", Category.VISUAL, false),
    SOUL("SoulSteps", "Синее пламя под ногами", Category.VISUAL, false),
    SNOWTRAIL("SnowTrail", "Снежный след", Category.VISUAL, false),
    HEARTS("Hearts", "Сердечки вокруг", Category.VISUAL, false),
    NOTES("Notes", "Ноты кружат у головы", Category.VISUAL, false),
    CHERRY("Sakura", "Лепестки сакуры", Category.VISUAL, false),
    PORTAL_FX("Portal", "Частицы портала", Category.VISUAL, false),
    ENCHANT_FX("Runes", "Руны зачарования", Category.VISUAL, false),
    SPARKS("Sparks", "Электрические искры по кругу", Category.VISUAL, false),
    GLOW_FX("GlowDust", "Светящаяся пыль", Category.VISUAL, false),
    TOTEM_FX("TotemAura", "Аура тотема", Category.VISUAL, false),
    CRIT_FX("CritTrail", "Шлейф из звёздочек", Category.VISUAL, false),
    CLOUDS("Clouds", "Облачка под ногами", Category.VISUAL, false),
    SMOKE_FX("Smoke", "Дымный шлейф", Category.VISUAL, false),
    EMERALD("Emerald", "Зелёные искры за вами", Category.VISUAL, false),
    LAVA_FX("LavaPops", "Брызги лавы вокруг", Category.VISUAL, false),
    ASH_FX("Ash", "Падающий пепел", Category.VISUAL, false),
    SCULK("SculkSouls", "Души скалка", Category.VISUAL, false),
    NAUTILUS_FX("Nautilus", "Морская магия вокруг", Category.VISUAL, false),
    SPORES("Spores", "Споры цветка", Category.VISUAL, false),
    CANDLE("Candles", "Огоньки по кругу", Category.VISUAL, false),
    COPPER("CopperRing", "Белые искры по кругу", Category.VISUAL, false),
    CHINA_HAT("ChinaHat", "Шляпа-конус из частиц (видно в F5)", Category.VISUAL, false),
    AMBIENCE("Ambience", "Своё время суток: ночь", Category.VISUAL, false),
    SNOWFALL("Blizzard", "Густой снегопад вокруг", Category.VISUAL, false),
    NY_FIREWORKS("Salute", "Новогодний салют в небе", Category.VISUAL, false),
    GARLAND("Garland", "Гирлянда вверху экрана", Category.VISUAL, false),
    NY_TIMER("NewYearTimer", "Сколько дней до Нового года", Category.VISUAL, false),
    FROST("Frost", "Иней по краям экрана", Category.VISUAL, false),
    BREATH("Breath", "Пар изо рта, как на морозе", Category.VISUAL, false),
    LAND_DUST("LandDust", "Пыль при приземлении", Category.VISUAL, false),
    SPLASH_FX("Splash", "Брызги из-под ног в воде", Category.VISUAL, false),
    VIGNETTE("Cinema", "Кинополосы сверху и снизу", Category.VISUAL, false),
    AURORA("Aurora", "Северное сияние в небе", Category.VISUAL, false),
    SPACE("Space", "Ночь, звёзды и туманность", Category.VISUAL, false),
    COMETS("Comets", "Падающие звёзды", Category.VISUAL, false),
    BLOCK_OVERLAY("BlockOverlay", "Обводка блока под прицелом", Category.VISUAL, false),
    MIST("Mist", "Туман у земли", Category.VISUAL, false),
    ASPECT("AspectRatio", "Растянутый экран", Category.VISUAL, false),
    SHADER_HANDS("ShaderHands", "Мягкое переливающееся свечение у рук", Category.VISUAL, false),
    HUD_SCALE("HUDSize", "Размер HUD: кнопки - и + на карточке или колесо мыши", Category.VISUAL, true),
    TELEGRAM("Telegram", "Сколько дней подписки осталось. Срок: .sub <дней> или .sub ГГГГ-ММ-ДД", Category.HUD, false, 4, 200),

    KILLER("Killer", "Наводит на других игроков, кроме белого списка (.wl)", Category.COMBAT, false),
    ZEROOX("Zeroox", "Игроки рядом (кроме .wl): прыжок + крит-удар, даже если стоите", Category.COMBAT, false),
    NO_FRIEND_DAMAGE("NoFriendDmg", "Нельзя бить игроков из белого списка (.wl)", Category.COMBAT, true),
    STEEL("Steel", "Выстрел из лука и бросок трезубца сами наводятся на игрока у прицела (кроме .wl)", Category.COMBAT, false),
    GG("Gg", "Сама наводится и бьёт игрока в зоне удара, камера не поворачивается (кроме .wl)", Category.COMBAT, false),
    AUTO_DUEL("AutoDuel", "Шлёт /duel случайному игроку из онлайна. ПКМ: интервал. Команда: .autoduel", Category.COMBAT, false),
    CRITI("Criti", "Игроки и враждебные мобы рядом: прыжок + крит-удар", Category.COMBAT, false),
    ELYTRA_HELP("ElytraHelp", "На элитрах: летит к игроку, кружит рядом и бьёт", Category.COMBAT, false),
    CLICK_PEARL("ClickPearl", "Бинд: бросок жемчуга и возврат слота", Category.COMBAT, true),
    TARGET_PEARL("TargetPearl", "Враг бросил жемчуг: кидает ваш жемчуг в точку его падения", Category.COMBAT, false),
    TALLIK("Tallik", "Тотем в левую руку. ПКМ: порог HP, СКМ: режим (HP/Always/Smart)", Category.COMBAT, false),
    JUDELOW("Judelow", "Копает блок под врагом и ставит кристалл на обсидиан/бедрок, когда враг прыгает", Category.COMBAT, false),
    NO_SLOW("Noslow", "Еда, щит и лук не замедляют ходьбу (щит и еда работают как обычно)", Category.COMBAT, false),
    NO_WEB("Noweb", "Паутина не замедляет", Category.COMBAT, false),
    NO_DELAY("Nodelay", "Убирает задержки: прыжок, установка блоков, использование предмета, ломание блоков", Category.COMBAT, false),

    NAME_PROTECT("NameProtect", "Свой ник: .np nick, донат: .np donate", Category.MISC, false),
    SHULKER("ShulkerPreview", "Содержимое шалкера при наведении", Category.MISC, true),
    GM1("gm1", "Настоящий креатив: одиночка сразу, на сервере через /gamemode (нужны права). ПКМ: скорость полёта", Category.MISC, false),
    OPTIMIZER("Optimizer", "Сам держит нужный FPS и возвращает графику. ПКМ: цель FPS", Category.MISC, false),
    FAST_MODE("FastMode", "Больше FPS: без облаков и теней, меньше частиц, дальность до 8 чанков", Category.MISC, false),
    TOGGLE_SPRINT("ToggleSprint", "Постоянный спринт", Category.MISC, false),
    DISCORD("Discord", "Показывает активность клиента в Discord (RPC). ID приложения: .discord <id>", Category.MISC, true),
    DROP_ALL("DropAll", "Кнопка в инвентаре: выкинуть все предметы", Category.MISC, true),
    ITEM_SCROLLER("ItemScroller", "Shift + зажатая ЛКМ или колёсико: быстро перекладывать. В сундуке кнопки всё/всё", Category.MISC, true),
    WELCOME("Welcome", "Анимация приветствия при запуске игры", Category.MISC, true),
    STREAMER("Streamer", "Прячет IP: скорборд, надпись справа сверху и статус Discord", Category.MISC, false),
    SOUNDPAD("SoundPad", "Панель звуков: свои .wav и звуки игры. Бинд или .soundpad открывает панель", Category.MISC, true),
    AUTO_FRIEND("AutoFriend", "Принимает заявки в друзья из чата (/friend accept ник). .tpyes: вкл/выкл", Category.MISC, false),
    COOLDOWNS("Cooldowns", "Перезарядка предметов и таймер боя", Category.HUD, true, 120, 60),
    NOTIFICATIONS("Notifications", "Уведомления о функциях и эффектах по центру", Category.HUD, true),
    SESSION("Session", "Сколько вы играете и сколько ударов нанесли", Category.HUD, false, 4, 250),
    INVENTORY_HUD("InventoryHUD", "Содержимое инвентаря на экране", Category.HUD, false, 120, 200),

    HIT_SOUND("HitSound", "Звук при ударе", Category.COMBAT, false),
    HIT_MARKER("HitMarker", "Крестик у прицела при ударе", Category.COMBAT, false),
    COMBO("Combo", "Счётчик ударов подряд", Category.COMBAT, false),
    LOW_HP("LowHealth", "Красные края экрана при низком здоровье", Category.COMBAT, false),
    TOTEM_COUNT("TotemCounter", "Сколько тотемов осталось", Category.COMBAT, false),
    ARMOR_ALERT("ArmorAlert", "Предупреждение, когда броня почти сломана", Category.COMBAT, false),

    AUTO_RESPAWN("AutoRespawn", "Сразу возрождает после смерти", Category.MISC, false),
    DEATH_COORDS("DeathCoords", "Пишет вам координаты смерти", Category.MISC, true),
    BG_FPS("BackgroundFPS", "Свёрнутая игра: 15 FPS", Category.MISC, true),
    LITE_LIGHT("LiteLight", "Больше FPS: без плавного освещения", Category.MISC, false),
    LOW_SIM("LowSimulation", "Одиночная игра: дальность симуляции 5 чанков", Category.MISC, false),
    FREECAM("Freecam", "Визуальный полёт: зависание в воздухе и полёт как в ГМ3. Бинд: переключить", Category.MISC, false, 4, 220);

    public enum Category {
        HUD("HUD"), VISUAL("Visual"), COMBAT("Combat"), MISC("Misc");
        public final String label;
        Category(String label) { this.label = label; }
    }

    /** TOGGLE: бинд переключает. HOLD: действует, пока держат. ACTION: одно действие по нажатию. */
    public enum Mode { TOGGLE, HOLD, ACTION }

    public final String title;
    public final String description;
    public final Category category;
    public boolean enabled;
    public int x, y;
    public int key = -1;
    public Mode mode = Mode.TOGGLE;
    public boolean wasDown;
    /** Размер элемента с последней отрисовки (для редактора HUD). */
    public int width = 40, height = 12;

    static {
        SOUNDPAD.mode = Mode.ACTION;
        ZOOM.mode = Mode.HOLD;
        ZOOM.key = GLFW.GLFW_KEY_C;
        CLICK_PEARL.mode = Mode.ACTION;
        CLICK_PEARL.key = GLFW.GLFW_KEY_G;
        ITEM_SCROLLER.mode = Mode.ACTION;
        FREECAM.mode = Mode.TOGGLE;
    }

    Module(String title, String description, Category category, boolean enabled) {
        this(title, description, category, enabled, 0, 0);
    }

    Module(String title, String description, Category category, boolean enabled, int x, int y) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.enabled = enabled;
        this.x = x;
        this.y = y;
    }

    public boolean movable() {
        return category == Category.HUD && this != GPS && this != NOTIFICATIONS;
    }

    public static Module byName(String name) {
        for (Module m : values()) {
            if (m.title.equalsIgnoreCase(name) || m.name().equalsIgnoreCase(name)) return m;
        }
        return null;
    }
}
