package ru.sevendays.banya

import android.app.Fragment
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView

@Suppress("DEPRECATION")
class GameFragment : Fragment() {
    private val host get() = activity as MainActivity
    private val game get() = host.game

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View =
        inflater.inflate(R.layout.fragment_game, container, false)

    override fun onViewCreated(view: View, state: Bundle?) {
        render(view)
        bindAction(view, R.id.work, Action.WORK)
        bindAction(view, R.id.buy, Action.BUY)
        bindAction(view, R.id.rest, Action.REST)
    }

    private fun bindAction(root: View, id: Int, action: Action) {
        root.findViewById<Button>(id).setOnClickListener {
            val feedback = root.findViewById<TextView>(R.id.feedback)
            val reason = game.unavailable(action)
            if (reason != null) {
                feedback.text = reason
                feedback.visibility = View.VISIBLE
                return@setOnClickListener
            }

            feedback.visibility = View.GONE
            host.play(action)
            if (game.outcome == null) render(root)
        }
    }

    private fun render(root: View) {
        val scenario = game.currentScenario
        val player = game.player
        val walkDay = game.day == Game.WALK_DAY

        root.findViewById<TextView>(R.id.day_counter).text =
            getString(R.string.day_counter, game.day, Game.scenarios.size)
        root.findViewById<TextView>(R.id.resources).text =
            "Бюджет ${player.money}   Энергия ${player.energy}/10   Готовность ${player.readiness}/100"
        root.findViewById<ProgressBar>(R.id.readiness_progress).progress = player.readiness.coerceAtLeast(0)
        root.findViewById<TextView>(R.id.scenario_title).text = scenario.title
        root.findViewById<TextView>(R.id.scenario_body).text = scenario.description
        root.findViewById<View>(R.id.walk_rule).visibility = if (walkDay) View.VISIBLE else View.GONE

        root.findViewById<Button>(R.id.work).text = "${scenario.work}\n${getString(R.string.work_cost)}"
        root.findViewById<Button>(R.id.buy).text = "${scenario.buy}\n${getString(R.string.buy_cost)}"
        val restCost = if (walkDay) R.string.walk_cost else R.string.rest_gain
        root.findViewById<Button>(R.id.rest).text = "${scenario.rest}\n${getString(restCost)}"

        val eventText = root.findViewById<TextView>(R.id.event_text)
        val record = game.history.lastOrNull()
        if (record != null) {
            eventText.text = listOfNotNull(
                "Событие дня ${record.day} — ${record.eventName}",
                record.eventEffect,
                record.comment
            ).joinToString("\n")
            eventText.visibility = View.VISIBLE
        }
    }
}
