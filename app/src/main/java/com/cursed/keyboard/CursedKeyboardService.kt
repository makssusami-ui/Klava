package com.cursed.keyboard

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import kotlin.random.Random

class CursedKeyboardService : InputMethodService() {

    private lateinit var sugButtons: List<Button>
    private var isShift = false
    private val autoSabotageChance = 0.40

    private val exactDict = mutableMapOf<String, MutableList<String>>()
    private val randomPhrases = mutableListOf<String>()

    private val rows = listOf(
        listOf("й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х"),
        listOf("ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж", "э"),
        listOf("⇧", "я", "ч", "с", "м", "и", "т", "ь", "б", "ю", "⌫"),
        listOf(",", "ПРОБЕЛ (40% РИСК)", ".", "↵")
    )

    override fun onCreate() {
        super.onCreate()
        loadDictionary()
    }

    private fun loadDictionary() {
        try {
            assets.open("cursed_dict.txt").bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val parts = line.split("|", limit = 2)
                    if (parts.size == 2) {
                        val key = parts[0].trim().lowercase()
                        val value = parts[1].trim()
                        if (key == "__any__") {
                            randomPhrases.add(value)
                        } else {
                            exactDict.getOrPut(key) { mutableListOf() }.add(value)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            randomPhrases.add("я сломал словарь, вызывайте санитаров")
        }
    }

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
                    textSize = if (label.length > 2) 12f else 17f
                    setTextColor(0xFFFFFFFF.toInt())
                    setBackgroundColor(
                        when {
                            label == "↵" -> 0xFF0A84FF.toInt()
                            label.length > 1 || label == "⇧" || label == "⌫" -> 0xFF2C2C2E.toInt()
                            else -> 0xFF3A3A3C.toInt()
                        }
                    )
                    setPadding(0, 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        when {
                            label.startsWith("ПРОБЕЛ") -> 4.2f
                            label == "↵" -> 1.4f
                            else -> 1f
                        }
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
            "↵" -> {
                val editorInfo = currentInputEditorInfo
                val action = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
                if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                    ic.performEditorAction(action)
                } else {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                }
                updateSuggestions()
            }
            "ПРОБЕЛ (40% РИСК)" -> {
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
        if (clean.isEmpty()) {
            return if (randomPhrases.isNotEmpty()) randomPhrases.shuffled().take(3)
            else listOf("я кста на унитазе сижу", "товарищ майор одобряет", "маме привет")
        }

        exactDict[clean]?.let { list ->
            if (list.isNotEmpty()) return list.shuffled().take(3)
        }

        for ((k, v) in exactDict) {
            if (k.startsWith(clean) && clean.length >= 3 && v.isNotEmpty()) {
                return v.shuffled().take(3)
            }
        }

        // Разнообразные сценарии порчи для любых редких слов
        val scenarios = listOf(
            { "$word... ОЙ БЛЯТЬ НЕ ТО НАЖАЛ" },
            { "так называемый «$word»" },
            { "$word (пишу из-под кровати, меня ищут санитары)" },
            { "недо-$word с привкусом отчаяния" },
            { "$word? Не слышал, я в запое" },
            { "[ДАННЫЕ УДАЛЕНЫ ТОВАРИЩЕМ МАЙОРОМ]" },
            { "$word (если чё, это не я писал, телефон взломали)" },
            { "${word}улечка-красотулечка, иди сюда" },
            { "$word — звучит как диагноз" },
            { if (randomPhrases.isNotEmpty()) "$word ${randomPhrases.random()}" else "$word (без негатива)" }
        )

        return scenarios.shuffled().take(3).map { it.invoke() }
    }

    private fun updateSuggestions() {
        val sugs = generateCursed(getCurrentWord())
        for (i in 0..2) {
            sugButtons[i].text = sugs.getOrElse(i) { "" }
        }
    }
}
