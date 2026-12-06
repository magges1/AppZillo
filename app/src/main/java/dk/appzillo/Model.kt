package dk.appzillo

/** En lille daglig opgave. [doneOn] er datoen (yyyy-MM-dd) den sidst blev klaret. */
data class DailyTask(
    val id: Long,
    val title: String,
    val xp: Int,
    val doneOn: String? = null,
) {
    fun isDone(today: String) = doneOn == today
}

data class Challenge(
    val emoji: String,
    val title: String,
    val description: String,
    val xp: Int,
)

/** Alt hvad appen husker mellem gange. */
data class GameState(
    val tasks: List<DailyTask>,
    val xp: Int = 0,
    val streak: Int = 0,
    val lastActiveDay: String? = null,
    val challengeDay: String? = null,
    val challengeIndex: Int = 0,
    val challengeDone: Boolean = false,
    val skipsUsed: Int = 0,
)

data class LevelInfo(
    val level: Int,
    val title: String,
    val xpIntoLevel: Int,
    val xpForNext: Int,
) {
    val progress: Float get() = xpIntoLevel.toFloat() / xpForNext
}

object Levels {
    private val titles = listOf(
        "Nybegynder", "Lærling", "Opdagelsesrejsende", "Eventyrer",
        "Vanehelt", "Mester", "Stormester", "Legende",
    )

    /** XP der skal til for at gå fra [level] til næste level. Bliver lidt sværere hver gang. */
    private fun xpNeeded(level: Int) = 50 + (level - 1) * 25

    fun forXp(xp: Int): LevelInfo {
        var level = 1
        var remaining = xp
        while (remaining >= xpNeeded(level)) {
            remaining -= xpNeeded(level)
            level++
        }
        val title = titles[(level - 1).coerceAtMost(titles.lastIndex)]
        return LevelInfo(level, title, remaining, xpNeeded(level))
    }
}

object Challenges {
    val all = listOf(
        Challenge("🚶", "Gå en kort tur", "Gå en tur på mindst 10 minutter – gerne uden telefonen i hånden.", 30),
        Challenge("🌳", "Find noget grønt", "Gå udenfor og find tre forskellige slags blade eller planter.", 25),
        Challenge("💧", "Vand-mester", "Drik 6 glas vand i løbet af dagen.", 20),
        Challenge("📵", "Skærmpause", "Læg telefonen væk i 30 minutter i træk.", 25),
        Challenge("☎️", "Ring til en", "Ring til en ven eller et familiemedlem bare for at snakke.", 30),
        Challenge("🧘", "Stræk ud", "Brug 5 minutter på at strække ud.", 15),
        Challenge("🪜", "Tag trappen", "Tag trappen i stedet for elevatoren i dag – eller gå op og ned ad trapper 3 gange.", 20),
        Challenge("🧹", "Turbo-oprydning", "Sæt en timer på 10 minutter og ryd op så meget du kan.", 25),
        Challenge("📖", "Læs lidt", "Læs 10 sider i en bog eller et blad.", 20),
        Challenge("🍎", "Frugt-dag", "Spis to stykker frugt eller en portion grønt ekstra i dag.", 20),
        Challenge("😊", "Gør en god gerning", "Gør noget pænt for en anden uden at blive bedt om det.", 30),
        Challenge("✍️", "Tre gode ting", "Skriv tre ting ned du er glad for i dag.", 15),
        Challenge("🌅", "Frisk luft", "Åbn vinduet og tag 10 dybe vejrtrækninger.", 10),
        Challenge("🏃", "Hurtig puls", "Lav 20 squats, 10 armbøjninger eller dans til en hel sang.", 25),
        Challenge("🛏️", "Tidlig i seng", "Gå i seng en halv time tidligere end du plejer.", 25),
        Challenge("🎵", "Ny musik", "Lyt til et helt album eller en kunstner du ikke kender.", 15),
        Challenge("🧺", "Klar til i morgen", "Gør tøj og taske klar til i morgen inden du går i seng.", 15),
        Challenge("🗺️", "Ny rute", "Gå eller cykel en vej du aldrig har taget før.", 30),
        Challenge("🍳", "Mesterkok", "Lav et måltid eller en snack fra bunden.", 30),
        Challenge("🙌", "Ros nogen", "Giv en oprigtig kompliment til mindst én person.", 15),
    )
}

val defaultTasks = listOf(
    DailyTask(1, "Red seng", 10),
    DailyTask(2, "Drik et glas vand når du står op", 5),
    DailyTask(3, "Ryd op i 5 minutter", 10),
    DailyTask(4, "Børst tænder morgen og aften", 5),
)
