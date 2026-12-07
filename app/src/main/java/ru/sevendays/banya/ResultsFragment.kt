package ru.sevendays.banya

import android.app.Fragment
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

@Suppress("DEPRECATION")
class ResultsFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View =
        inflater.inflate(R.layout.fragment_results, container, false)

    override fun onViewCreated(view: View, state: Bundle?) {
        val host = activity as MainActivity
        val game = host.game
        val outcome = requireNotNull(game.outcome)
        val history = game.history
        val ranked = history.sortedByDescending { it.readinessChange }
        val spentMoney = history.filter { it.moneyChange < 0 }.sumOf { -it.moneyChange }
        val spentEnergy = history.filter { it.energyChange < 0 }.sumOf { -it.energyChange }

        view.findViewById<TextView>(R.id.result_title).text =
            if (outcome == Outcome.WIN) "Баня готова!" else "Поход сорвался"
        view.findViewById<TextView>(R.id.result_body).text = when (outcome) {
            Outcome.WIN -> "Ты собрал нужную готовность. Друзей можно звать в баню."
            Outcome.NO_ENERGY -> "Энергия закончилась."
            Outcome.NO_MONEY -> "Бюджет закончился."
            Outcome.NO_TIME -> "Семь дней прошли, а готовности не хватило."
        }
        val player = game.player
        view.findViewById<TextView>(R.id.final_resources).text =
            "Готовность ${player.readiness}/${Game.GOAL}"
        view.findViewById<TextView>(R.id.summary).text = buildString {
            appendLine("Остаток бюджета ${player.money} · Энергия ${player.energy}/10")
            appendLine("Расходы с учётом событий дня")
            appendLine("Бюджет $spentMoney · Энергия $spentEnergy")
            ranked.firstOrNull()?.let { appendLine("Лучший день ${it.day} · ${signed(it.readinessChange)}") }
            ranked.lastOrNull()?.let { append("Худший день ${it.day} · ${signed(it.readinessChange)}") }
        }

        val list = view.findViewById<LinearLayout>(R.id.history)
        for (record in history) {
            val row = layoutInflater.inflate(R.layout.item_day, list, false)
            row.findViewById<TextView>(R.id.history_title).text = "День ${record.day}"
            row.findViewById<TextView>(R.id.history_action).text = record.actionName
            row.findViewById<TextView>(R.id.history_event).text =
                "${record.eventName} · ${record.eventEffect}"
            if (record.comment != null) {
                val comment = row.findViewById<TextView>(R.id.history_comment)
                comment.text = record.comment
                comment.visibility = View.VISIBLE
            }
            row.findViewById<TextView>(R.id.history_money).text = "Бюджет ${signed(record.moneyChange)}"
            row.findViewById<TextView>(R.id.history_energy).text = "Энергия ${signed(record.energyChange)}"
            row.findViewById<TextView>(R.id.history_ready).text = "Готовность ${signed(record.readinessChange)}"
            list.addView(row)
        }
        view.findViewById<Button>(R.id.restart).setOnClickListener { host.restart() }
    }
}
