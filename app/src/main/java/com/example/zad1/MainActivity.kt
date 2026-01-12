package com.example.zad1

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.zad1.ui.theme.Zad1Theme

data class Question(val text: String, val answer: Boolean)

// pytania w jednym miejscu (żeby Activity znała liczbę pytań)
private val QUESTIONS = listOf(
    Question("Andy Rubin był głównym założycielem firmy Android Inc.", true),
    Question("Kotlin jest starszy od Javy.", false),
    Question("Android nie bazuje na Linuksie.", false)
)

// klucze do Bundle
private const val KEY_INDEX = "current_question_index"
private const val KEY_SCORE = "current_score"
private const val KEY_HINT_SHOWN_SET = "hint_shown_set" // zapisujemy, dla których pytań była podpowiedź

// klucze do Intent
const val KEY_EXTRA_ANSWER = "correct_answer"
const val KEY_EXTRA_ANSWER_SHOWN = "answer_shown"

class MainActivity : ComponentActivity() {

    private var indexState by mutableIntStateOf(0)
    private var scoreState by mutableIntStateOf(0)

    // dla których pytań użyto podpowiedzi (po indeksie pytania)
    private var hintShown: BooleanArray = BooleanArray(QUESTIONS.size) { false }

    // launcher do startowania PromptActivity i odbioru wyniku (wg pracowni)
    private val hintLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val shown = result.data?.getBooleanExtra(KEY_EXTRA_ANSWER_SHOWN, false) ?: false
            if (shown) {
                hintShown[indexState] = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState != null) {
            indexState = savedInstanceState.getInt(KEY_INDEX, 0)
            scoreState = savedInstanceState.getInt(KEY_SCORE, 0)

            val set = savedInstanceState.getIntArray(KEY_HINT_SHOWN_SET) ?: intArrayOf()
            hintShown = BooleanArray(QUESTIONS.size) { false }
            for (i in set) {
                if (i in hintShown.indices) hintShown[i] = true
            }
        }

        setContent {
            Zad1Theme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
                    QuizApp(
                        questions = QUESTIONS,
                        index = indexState,
                        score = scoreState,
                        hintWasShownForThisQuestion = hintShown.getOrNull(indexState) ?: false,
                        onIndexChange = { indexState = it },
                        onScoreChange = { scoreState = it },
                        onShowHint = {
                            val intent = Intent(this, PromptActivity::class.java)
                            intent.putExtra(KEY_EXTRA_ANSWER, QUESTIONS[indexState].answer)
                            hintLauncher.launch(intent) // ✅ zamiast startActivity()
                        },
                        onFinishQuiz = {
                            // reset wszystko
                            indexState = 0
                            scoreState = 0
                            hintShown = BooleanArray(QUESTIONS.size) { false }
                        }
                    )
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_INDEX, indexState)
        outState.putInt(KEY_SCORE, scoreState)

        // zapisujemy indeksy pytań, gdzie była podpowiedź
        val usedList = ArrayList<Int>()
        for (i in hintShown.indices) {
            if (hintShown[i]) usedList.add(i)
        }
        outState.putIntArray(KEY_HINT_SHOWN_SET, usedList.toIntArray())
    }
}

@Composable
fun QuizApp(
    questions: List<Question>,
    index: Int,
    score: Int,
    hintWasShownForThisQuestion: Boolean,
    onIndexChange: (Int) -> Unit,
    onScoreChange: (Int) -> Unit,
    onShowHint: () -> Unit,
    onFinishQuiz: () -> Unit
) {
    val context = LocalContext.current

    var answered by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    if (finished) {
        ResultScreen(score, questions.size) {
            answered = false
            finished = false
            onFinishQuiz()
        }
        return
    }

    fun handleAnswer(userAnswer: Boolean) {
        if (answered) return


        if (hintWasShownForThisQuestion) {
            Toast.makeText(
                context,
                "Nie możesz odpowiedzieć – użyto podpowiedzi.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val correct = questions[index].answer == userAnswer
        if (correct) onScoreChange(score + 1)

        Toast.makeText(context, if (correct) "Dobrze!" else "Źle!", Toast.LENGTH_SHORT).show()
        answered = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(text = questions[index].text, modifier = Modifier.padding(16.dp))

        Button(
            onClick = { handleAnswer(true) },
            enabled = !answered,
            modifier = Modifier.width(160.dp).padding(6.dp)
        ) { Text("Prawda") }

        Button(
            onClick = { handleAnswer(false) },
            enabled = !answered,
            modifier = Modifier.width(160.dp).padding(6.dp)
        ) { Text("Fałsz") }

        Button(
            onClick = { onShowHint() },
            modifier = Modifier.width(160.dp).padding(6.dp)
        ) { Text("Podpowiedź") }

        Button(
            onClick = {
                if (!answered) return@Button
                if (index == questions.lastIndex) {
                    finished = true
                } else {
                    onIndexChange(index + 1)
                    answered = false
                }
            },
            modifier = Modifier.width(160.dp).padding(6.dp)
        ) { Text("Następne") }
    }
}

@Composable
fun ResultScreen(score: Int, total: Int, onRestart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.White),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Twój wynik: $score / $total")
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRestart) { Text("Zagraj ponownie") }
    }
}
