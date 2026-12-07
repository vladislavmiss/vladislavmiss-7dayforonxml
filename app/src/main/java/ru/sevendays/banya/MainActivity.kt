package ru.sevendays.banya

import android.app.Activity
import android.app.Fragment
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets

// Platform fragments keep this project buildable with the locally installed Android SDK.
@Suppress("DEPRECATION")
class MainActivity : Activity() {
    var game = Game()
        private set

    private val savedGame by lazy { getSharedPreferences("banya_game", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val moves = savedInstanceState?.getStringArrayList("moves")
            ?: savedGame.getString("moves", "").orEmpty().split(",")
        moves.mapNotNull { name -> Action.entries.find { it.name == name } }
            .forEach { game.play(it) }

        setContentView(R.layout.activity_main)
        val host = findViewById<View>(R.id.fragment_host)
        host.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
        host.requestApplyInsets()
        if (savedInstanceState == null) showCurrentScreen()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putStringArrayList("moves", ArrayList(game.actions.map { it.name }))
        super.onSaveInstanceState(outState)
    }

    fun play(action: Action) {
        if (game.play(action) == null) return
        saveProgress()
        if (game.outcome != null) showCurrentScreen()
    }

    fun restart() {
        game = Game()
        saveProgress()
        showCurrentScreen()
    }

    private fun saveProgress() {
        savedGame.edit().putString("moves", game.actions.joinToString(",") { it.name }).apply()
    }

    private fun showCurrentScreen() {
        val fragment: Fragment = if (game.outcome == null) GameFragment() else ResultsFragment()
        fragmentManager.beginTransaction().replace(R.id.fragment_host, fragment).commit()
    }
}
