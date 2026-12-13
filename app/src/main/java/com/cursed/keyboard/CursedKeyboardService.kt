package com.cursed.keyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import kotlin.random.Random

class CursedKeyboardService : InputMethodService() {

    private lateinit var sugButtons: List<Button>
    private var isShift = false
    private val autoSabotageChance = 0.65

    private val rows = listOf(
        listOf("й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х"),
        listOf("ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж", "э"),
        listOf("⇧", "я", "ч", "с", "м", "и", "т", "ь", "б", "ю", "⌫"),
        listOf(",", "ПРОБЕЛ (РИСК)", ".")
    )

    private val dictionary = mapOf(
        "привет" to listOf("привет, пупсик", "чо надо, псина", "привет (я не мылся 4 дня)"),
        "как" to listOf("каком кверху", "как у деда с простатой", "какать хочется"),
        "дела" to listOf("дела у прокурора", "депрессия и геморрой", "долги по микрозаймам"),
        "да" to listOf("пизда", "да, мой господин", "да (я вру)"),
        "нет" to listOf("пидора ответ", "нет, иди нахуй", "неа, я в запое"),
        "ок" to listOf("окей бумер", "отсоси колено", "очко себе зашей"),
        "хорошо" to listOf("хуево на самом деле", "хочу пельменей", "хрю-хрю"),
        "спс" to listOf("соси писю сладко", "спасибо в карман не положишь", "спермотоксикоз"),
        "мама" to listOf("маман", "женщина которая меня родила", "главный босс"),
        "я" to listOf("я, великий и ужасный", "я (у меня глисты)", "моя жалкая тушка"),
        "ты" to listOf("ты, кусок мяса", "ты (кста воняешь)", "твое величество"),
        "школа" to listOf("колония строгого режима", "шарага", "цирк уродов"),
        "го" to listOf("го в дурку", "го сосаться", "го нахуй"),
        "хз" to listOf("хуй знает", "хронический запор", "хочу зарплату")
    )

    private val suffixes = listOf(
        "(я обкончался)", "бля", "нахуй", "(извините, пукнул)",
        "в жопу", "и точка.", "по-братски", "(не баньте)", "с подливой"
    )

    private val cursedWords = listOf(
        "пенис", "пельмени", "глисты", "кринж", "понос", "скуф", "биба"
    )

    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.keyboard_view, null)
        sugButtons = listOf(
            root.findViewById(R.id.sug1),
            root.findViewById(R.id.sug2),
            root.findViewById(R.id.sug3)
        )

        sugButtons.forEach { btn ->
            btn.setOnClickListener {
                replaceCurrentWord(btn.text.toString())
            }
        }

        val container = root.findViewById<LinearLayout>(R.id.keys_container)
        buildKeyboard(container)
        updateSuggestions()
        return root
    }

    private fun buildKeyboard(container: LinearLayout) {
        val density = resources.displayMetrics.density
        val keyHeight = (46 * density).toInt()
        val margin = (2 * density).toInt()

        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    keyHeight
                ).apply { setMargins(0, margin, 0, margin) }
            }

            for (label in row) {
                val btn = Button(this).apply {
                    text = label
                    textSize = if (label.length > 2) 13f else 17f
                    setTextColor(0xFFFFFFFF.toInt())
                    setBackgroundColor(if (label.length > 1 || label == "⇧" || label == "⌫") 0xFF2C2C2E.toInt() else 0xFF3A3A3C.toInt())
                    setPadding(0, 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        if (label.startsWith("ПРОБЕЛ")) 4.5f else 1f
                    ).apply { setMargins(margin, 0, margin, 0) }

                    setOnClickListener { handleKeyPress(label) }
                }
                rowLayout.addView(btn)
            }
            container.addView(rowLayout)
        }
    }

    private fun handleKeyPress(key: String) {
        val ic = currentInputConnection ?: return

        when (key) {
            "⌫" -> {
                ic.deleteSurroundingText(1, 0)
                updateSuggestions()
            }
            "⇧" -> {
                isShift = !isShift
            }
            "ПРОБЕЛ (РИСК)" -> {
                val word = getCurrentWord()
                if (word.isNotEmpty() && Random.nextDouble() < autoSabotageChance) {
                    val sugs = generateCursed(word)
                    replaceCurrentWord(sugs.random())
                } else {
                    ic.commitText(" ", 1)
                    updateSuggestions()
                }
            }
            else -> {
                val charToInsert = if (isShift && key.length == 1) {
                    isShift = false
                    key.uppercase()
                } else key

                ic.commitText(charToInsert, 1)
                updateSuggestions()
            }
        }
    }

    private fun getCurrentWord(): String {
        val ic = currentInputConnection ?: return ""
        val before = ic.getTextBeforeCursor(50, 0)?.toString() ?: ""
        val match = Regex("[а-яА-ЯёЁa-zA-Z]+$").find(before)
        return match?.value ?: ""
    }

    private fun replaceCurrentWord(replacement: String) {
        val ic = currentInputConnection ?: return
        val word = getCurrentWord()
        if (word.isNotEmpty()) {
            ic.deleteSurroundingText(word.length, 0)
        }
        ic.commitText("$replacement ", 1)
        updateSuggestions()
    }

    private fun generateCursed(word: String): List<String> {
        val clean = word.lowercase()
        if (clean.isEmpty()) return listOf("я кста какаю", "скинь нюдсы", "маме привет")

        dictionary[clean]?.let { return it }

        for ((k, v) in dictionary) {
            if (k.startsWith(clean) && clean.length >= 2) return v
        }

        val r1 = "$word ${suffixes.random()}"
        val r2 = "$word-${cursedWords.random()}"
        val r3 = word.mapIndexed { i, c -> if (i % 2 == 1) c.uppercaseChar() else c.lowercaseChar() }.joinToString("") + " 🤡"
        return listOf(r1, r2, r3)
    }

    private fun updateSuggestions() {
        val sugs = generateCursed(getCurrentWord())
        for (i in 0..2) {
            sugButtons[i].text = sugs.getOrElse(i) { "" }
        }
    }
}
