package dk.appzillo

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.random.Random

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = GameRepository(app)

    var state by mutableStateOf(repo.load())
        private set

    /** Datoen appen regner som "i dag". Opdateres når appen åbnes igen. */
    var today by mutableStateOf(LocalDate.now().toString())
        private set

    val level: LevelInfo get() = Levels.forXp(state.xp)

    val challenge: Challenge get() = Challenges.all[state.challengeIndex.coerceIn(0, Challenges.all.lastIndex)]

    val skipsLeft: Int get() = (MAX_SKIPS - state.skipsUsed).coerceAtLeast(0)

    /** Streak der vises: hvis du ikke har lavet noget i går eller i dag, er den brudt. */
    val visibleStreak: Int
        get() {
            val last = state.lastActiveDay ?: return 0
            val yesterday = LocalDate.parse(today).minusDays(1).toString()
            return if (last == today || last == yesterday) state.streak else 0
        }

    /** En nyere version på GitHub, hvis der er en. */
    var availableUpdate by mutableStateOf<AppUpdate?>(null)
        private set

    val installedVersion: String = UpdateChecker.installedVersionName(app)

    private var lastUpdateCheck = 0L

    init {
        refreshDay()
    }

    /**
     * Tjekker GitHub for en nyere version. Automatiske tjek sker højst én gang i timen;
     * ved [manual] tjek får brugeren altid et svar via [onResult].
     */
    fun checkForUpdates(manual: Boolean = false, onResult: (String) -> Unit = {}) {
        val now = System.currentTimeMillis()
        if (!manual && now - lastUpdateCheck < 60 * 60 * 1000) return
        lastUpdateCheck = now
        viewModelScope.launch {
            try {
                val update = UpdateChecker.check(getApplication())
                availableUpdate = update
                if (manual) {
                    onResult(
                        if (update == null) "Du har den nyeste version ($installedVersion)"
                        else "Version ${update.versionName} er klar til download!"
                    )
                }
            } catch (e: Exception) {
                if (manual) onResult("Kunne ikke tjekke for opdateringer – er du på nettet?")
            }
        }
    }

    fun dismissUpdate() {
        availableUpdate = null
    }

    /** Kaldes når appen kommer frem – sørger for ny udfordring hvis det er blevet en ny dag. */
    fun refreshDay() {
        today = LocalDate.now().toString()
        if (state.challengeDay != today) {
            update(
                state.copy(
                    challengeDay = today,
                    challengeIndex = pickChallenge(today, 0, exclude = -1),
                    challengeDone = false,
                    skipsUsed = 0,
                )
            )
        }
    }

    /** Returnerer en besked til brugeren, fx "+10 XP". */
    fun toggleTask(id: Long): String? {
        val task = state.tasks.find { it.id == id } ?: return null
        return if (task.isDone(today)) {
            update(
                state.copy(
                    tasks = state.tasks.map { if (it.id == id) it.copy(doneOn = null) else it },
                    xp = (state.xp - task.xp).coerceAtLeast(0),
                )
            )
            null
        } else {
            val withTask = state.copy(
                tasks = state.tasks.map { if (it.id == id) it.copy(doneOn = today) else it },
            )
            reward(withTask, task.xp)
        }
    }

    fun completeChallenge(): String? {
        if (state.challengeDone) return null
        return reward(state.copy(challengeDone = true), challenge.xp)
    }

    fun skipChallenge() {
        if (state.challengeDone || skipsLeft == 0) return
        val skips = state.skipsUsed + 1
        update(
            state.copy(
                skipsUsed = skips,
                challengeIndex = pickChallenge(today, skips, exclude = state.challengeIndex),
            )
        )
    }

    fun addTask(title: String, xp: Int) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val nextId = (state.tasks.maxOfOrNull { it.id } ?: 0) + 1
        update(state.copy(tasks = state.tasks + DailyTask(nextId, clean, xp)))
    }

    fun deleteTask(id: Long) {
        update(state.copy(tasks = state.tasks.filterNot { it.id == id }))
    }

    /** Giver XP, opdaterer streak og fortæller om man er steget i level. */
    private fun reward(base: GameState, xp: Int): String {
        val levelBefore = Levels.forXp(base.xp).level
        val newStreak = when (base.lastActiveDay) {
            today -> base.streak
            LocalDate.parse(today).minusDays(1).toString() -> base.streak + 1
            else -> 1
        }
        val newState = base.copy(xp = base.xp + xp, streak = newStreak, lastActiveDay = today)
        update(newState)
        val levelAfter = Levels.forXp(newState.xp)
        return if (levelAfter.level > levelBefore) {
            "🎉 Level ${levelAfter.level}! Du er nu ${levelAfter.title}"
        } else {
            "+$xp XP"
        }
    }

    private fun pickChallenge(day: String, skips: Int, exclude: Int): Int {
        val random = Random(day.hashCode() * 31 + skips)
        var index = random.nextInt(Challenges.all.size)
        if (index == exclude) index = (index + 1) % Challenges.all.size
        return index
    }

    private fun update(newState: GameState) {
        state = newState
        repo.save(newState)
    }

    private companion object {
        const val MAX_SKIPS = 2
    }
}
