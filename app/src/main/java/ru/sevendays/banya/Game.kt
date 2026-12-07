package ru.sevendays.banya

class Player {
    var money = 100
        private set
    var energy = 10
        private set
    var readiness = 0
        private set

    fun changeMoney(amount: Int) { money += amount }
    fun changeEnergy(amount: Int) { energy = (energy + amount).coerceIn(0, 10) }
    fun changeReadiness(amount: Int) { readiness += amount }
}

abstract class Event(val name: String) {
    abstract fun apply(player: Player): String
}

class FixedEvent(name: String, private val readiness: Int) : Event(name) {
    override fun apply(player: Player): String {
        player.changeReadiness(readiness)
        return "Готовность ${signed(readiness)}"
    }
}

class MoneyPlus(name: String, private val money: Int) : Event(name) {
    override fun apply(player: Player): String {
        player.changeMoney(money)
        return "Бюджет ${signed(money)}"
    }
}

class ConditionalEvent(name: String) : Event(name) {
    override fun apply(player: Player): String {
        val bonus = if (player.energy > 4) 8 else 2
        player.changeReadiness(bonus)
        return "Готовность +$bonus"
    }
}

enum class Action { WORK, BUY, REST }
enum class Outcome { WIN, NO_MONEY, NO_ENERGY, NO_TIME }

data class DayRecord(
    val day: Int,
    val actionName: String,
    val eventName: String,
    val eventEffect: String,
    val moneyChange: Int,
    val energyChange: Int,
    val readinessChange: Int,
    val comment: String?
)

data class Scenario(
    val title: String,
    val description: String,
    val work: String,
    val buy: String,
    val rest: String = "Отдохнуть"
) {
    fun actionName(action: Action) = when (action) {
        Action.WORK -> work
        Action.BUY -> buy
        Action.REST -> rest
    }
}

class Game {
    val player = Player()
    private val records = mutableListOf<DayRecord>()
    private val acceptedActions = mutableListOf<Action>()

    val history: List<DayRecord> get() = records.toList()
    val actions: List<Action> get() = acceptedActions.toList()
    val day: Int get() = records.size + 1
    val currentScenario: Scenario get() = scenarios[day - 1]

    val outcome: Outcome?
        get() = when {
            player.energy <= 0 -> Outcome.NO_ENERGY
            player.money <= 0 -> Outcome.NO_MONEY
            player.readiness >= GOAL -> Outcome.WIN
            day > scenarios.size -> Outcome.NO_TIME
            else -> null
        }

    fun unavailable(action: Action): String? = when {
        outcome != null -> "Игра завершена."
        action == Action.WORK && player.energy < 2 -> "Для работы нужны 2 единицы энергии."
        action == Action.BUY && player.money < 25 -> "Для покупки нужно 25 бюджета."
        action == Action.REST && day == WALK_DAY && player.money < 20 ->
            "Для прогулки нужно 20 бюджета."
        else -> null
    }

    fun play(action: Action): DayRecord? {
        if (unavailable(action) != null) return null

        val moneyBefore = player.money
        val energyBefore = player.energy
        val readinessBefore = player.readiness
        val actionName = currentScenario.actionName(action)

        when (action) {
            Action.WORK -> {
                player.changeEnergy(-2)
                player.changeReadiness(15)
            }
            Action.BUY -> {
                player.changeMoney(-25)
                player.changeReadiness(20)
            }
            Action.REST -> if (day == WALK_DAY) {
                player.changeMoney(-20)
                player.changeEnergy(4)
            } else {
                player.changeEnergy(2)
            }
        }

        val comment = when {
            day == WALK_DAY && action != Action.REST -> {
                player.changeReadiness(-SKIPPED_WALK_PENALTY)
                "Семья отменила обещанную помощь. Готовность −$SKIPPED_WALK_PENALTY."
            }
            day == WALK_DAY -> "Прогулка с женой состоялась."
            day == 5 -> "Провели пробную топку."
            else -> null
        }

        val event = when {
            day == 1 && action == Action.WORK -> events[0]
            day == 3 && action == Action.WORK -> events[1]
            day == 1 && action == Action.BUY -> events[2]
            day == 2 && action == Action.BUY -> events[3]
            day == 6 && action == Action.BUY -> events[4]
            day == 3 && action == Action.REST -> events[5]
            day == 5 -> events[6]
            else -> events[7]
        }

        val effect = event.apply(player)
        val record = DayRecord(
            day, actionName, event.name, effect,
            player.money - moneyBefore,
            player.energy - energyBefore,
            player.readiness - readinessBefore,
            comment
        )
        records.add(record)
        acceptedActions.add(action)
        return record
    }

    companion object {
        const val GOAL = 100
        const val WALK_DAY = 4
        const val SKIPPED_WALK_PENALTY = 42

        private val events = listOf(
            FixedEvent("Сосед помог нарубить дрова", 5),
            FixedEvent("Лесник подарил запасной веник", 5),
            MoneyPlus("Дрова оказались со скидкой", 10),
            FixedEvent("Уборщица плохо убралась", -5),
            MoneyPlus("В магазине сделали скидку на закуски", 5),
            MoneyPlus("Наушники сломались. Пришлось купить новые", -15),
            ConditionalEvent("Пробная топка"),
            FixedEvent("Друг привёз запасное полотенце", 1)
        )

        val scenarios = listOf(
            Scenario("Дрова для печи", "До бани ещё неделя, а печь пока нечем топить.",
                "Нарубить дрова", "Купить берёзовые дрова"),
            Scenario("Уборка бани", "Баня заросла паутиной. Пора навести порядок.",
                "Отмыть баню", "Нанять уборщицу"),
            Scenario("Веники к парной", "В парной пригодятся свежие берёзовые веники.",
                "Сходить в лес за ветками", "Купить готовые веники", "Поспать"),
            Scenario("Время для семьи", "Друзья ждут приглашения, а ты обещал жене прогулку.",
                "Подготовить раздевалку", "Купить банные принадлежности", "Погулять с женой"),
            Scenario("Пробная топка", "Печь барахлит. После хода состоится пробная топка.",
                "Почистить печь", "Вызвать мастера"),
            Scenario("Угощение для друзей", "Завтра баня. Пора подготовить стол и закуски.",
                "Накрыть на стол", "Купить закуски и напитки", "Выспаться"),
            Scenario("Последний шанс", "Друзья уже собираются. Остался один ход.",
                "Закончить подготовку", "Заказать срочную помощь")
        )
    }
}

fun signed(value: Int): String = when {
    value > 0 -> "+$value"
    value < 0 -> "−${-value}"
    else -> "0"
}

