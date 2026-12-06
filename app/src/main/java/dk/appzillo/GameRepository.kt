package dk.appzillo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Gemmer spillets tilstand lokalt på telefonen (SharedPreferences). */
class GameRepository(context: Context) {
    private val prefs = context.getSharedPreferences("appzillo", Context.MODE_PRIVATE)

    fun load(): GameState {
        val tasksJson = prefs.getString(KEY_TASKS, null)
        val tasks = if (tasksJson == null) defaultTasks else parseTasks(tasksJson)
        return GameState(
            tasks = tasks,
            xp = prefs.getInt(KEY_XP, 0),
            streak = prefs.getInt(KEY_STREAK, 0),
            lastActiveDay = prefs.getString(KEY_LAST_ACTIVE, null),
            challengeDay = prefs.getString(KEY_CHALLENGE_DAY, null),
            challengeIndex = prefs.getInt(KEY_CHALLENGE_INDEX, 0),
            challengeDone = prefs.getBoolean(KEY_CHALLENGE_DONE, false),
            skipsUsed = prefs.getInt(KEY_SKIPS, 0),
        )
    }

    fun save(state: GameState) {
        prefs.edit()
            .putString(KEY_TASKS, tasksToJson(state.tasks))
            .putInt(KEY_XP, state.xp)
            .putInt(KEY_STREAK, state.streak)
            .putString(KEY_LAST_ACTIVE, state.lastActiveDay)
            .putString(KEY_CHALLENGE_DAY, state.challengeDay)
            .putInt(KEY_CHALLENGE_INDEX, state.challengeIndex)
            .putBoolean(KEY_CHALLENGE_DONE, state.challengeDone)
            .putInt(KEY_SKIPS, state.skipsUsed)
            .apply()
    }

    private fun parseTasks(json: String): List<DailyTask> {
        val array = JSONArray(json)
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            DailyTask(
                id = o.getLong("id"),
                title = o.getString("title"),
                xp = o.getInt("xp"),
                doneOn = if (o.isNull("doneOn")) null else o.getString("doneOn"),
            )
        }
    }

    private fun tasksToJson(tasks: List<DailyTask>): String {
        val array = JSONArray()
        tasks.forEach { t ->
            array.put(
                JSONObject()
                    .put("id", t.id)
                    .put("title", t.title)
                    .put("xp", t.xp)
                    .put("doneOn", t.doneOn ?: JSONObject.NULL)
            )
        }
        return array.toString()
    }

    private companion object {
        const val KEY_TASKS = "tasks"
        const val KEY_XP = "xp"
        const val KEY_STREAK = "streak"
        const val KEY_LAST_ACTIVE = "lastActiveDay"
        const val KEY_CHALLENGE_DAY = "challengeDay"
        const val KEY_CHALLENGE_INDEX = "challengeIndex"
        const val KEY_CHALLENGE_DONE = "challengeDone"
        const val KEY_SKIPS = "skipsUsed"
    }
}
