package com.example.kalkulator

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Stack

class MainActivity : AppCompatActivity() {
    private lateinit var workingsTV: TextView
    private lateinit var resultTV: TextView
    private var justEvaluated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        workingsTV = findViewById(R.id.workingsTV)
        resultTV = findViewById(R.id.resultTV)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    fun numberAction(view: View) {
        val btn = view as Button
        val value = btn.text.toString()

        if (justEvaluated) {
            workingsTV.text = ""
            resultTV.text = ""
            justEvaluated = false
        }

        if (value == "+/-") {
            toggleSign()
            return
        }

        if (value == ".") {
            val last = getLastNumber()
            if (last.contains(".")) return
            if (last.isEmpty()) workingsTV.append("0")
        }
        workingsTV.append(value)
    }

    // Fungsi Operator
    fun operationAction(view: View) {
        val btn = view as Button
        var op = btn.text.toString()

        if (op == "X") op = "*"

        val cur = workingsTV.text.toString()
        if (cur.isEmpty()) {
            if (op == "-") workingsTV.append(op)
            return
        }

        val last = cur.last()
        if (last.isOperator()) {
            workingsTV.text = cur.dropLast(1) + op
        } else {
            workingsTV.append(op)
        }
        justEvaluated = false
    }
    // Backspace hanya hapus 1 karakter terakhir
    fun backSpaceAction(view: View) {
        val cur = workingsTV.text.toString()
        if (cur.isNotEmpty()) {
            workingsTV.text = cur.dropLast(1)
        }
        resultTV.text = ""
        justEvaluated = false
    }

    // All clear hapus semua isi
    fun allClearAction(view: View) {
        workingsTV.text = ""
        resultTV.text = ""
        justEvaluated = false
    }

    // Menghitung hasil
    fun equalsAction(view: View) {
        val expr = workingsTV.text.toString()
        if (expr.isBlank()) return

        try {
            val result = evaluateExpression(expr)
            resultTV.text = formatResult(result)
            justEvaluated = true
        } catch (e: Exception) {
            resultTV.text = "Error"
        }
    }

    private fun getLastNumber(): String {
        val s = workingsTV.text.toString()
        if (s.isEmpty()) return ""
        var i = s.length - 1
        val sb = StringBuilder()
        while (i >= 0) {
            val c = s[i]
            if (c.isDigit() || c == '.') {
                sb.append(c)
                i--
            } else if (c == '-' && (i == 0 || s[i - 1].isOperator() || s[i - 1] == '(')) {
                sb.append(c)
                break
            } else break
        }
        return sb.reverse().toString()
    }

    private fun toggleSign() {
        val s = workingsTV.text.toString()
        if (s.isEmpty()) {
            workingsTV.append("-")
            return
        }

        val lastNum = getLastNumber()
        if (lastNum.isEmpty()) {
            val lastChar = s.last()
            if (lastChar.isOperator() || lastChar == '(') workingsTV.append("-")
            return
        }

        val idx = s.lastIndexOf(lastNum)
        val newNum = if (lastNum.startsWith("-")) lastNum.removePrefix("-") else "-$lastNum"
        workingsTV.text = s.substring(0, idx) + newNum
    }

    private fun Char.isOperator(): Boolean {
        return this == '+' || this == '-' || this == '*' || this == '/' || this == '%'
    }

    private fun evaluateExpression(expression: String): Double {
        val s = expression.replace(" ", "")
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c.isDigit() || c == '.') {
                val sb = StringBuilder()
                while (i < s.length && (s[i].isDigit() || s[i] == '.')) {
                    sb.append(s[i]); i++
                }
                tokens.add(sb.toString())
            } else if (c == '-' && (i == 0 || s[i - 1].isOperator() || s[i - 1] == '(')) {
                val sb = StringBuilder()
                sb.append('-'); i++
                while (i < s.length && (s[i].isDigit() || s[i] == '.')) {
                    sb.append(s[i]); i++
                }
                tokens.add(sb.toString())
            } else if (c == '+' || c == '-' || c == '*' || c == '/' || c == '%') {
                tokens.add(c.toString()); i++
            } else {
                throw IllegalArgumentException ("Invalid character: $c")
            }
        }

        val output = mutableListOf<String>()
        val ops = Stack<String>()
        val prec = mapOf("*" to 3, "/" to 3, "%" to 3, "+" to 2, "-" to 2)
        // val rightAssoc = setOf("^")

        for (token in tokens) {
            val num = token.toDoubleOrNull()
            if (num != null) {
                output.add(token)
            } else if (token == "(") {
                ops.push(token)
            } else if (token == ")") {
                while (!ops.isEmpty() && ops.peek() != "(") output.add(ops.pop())
                if (ops.isEmpty()) throw IllegalArgumentException("Mismatched parentheses")
                ops.pop()
            } else {
                while (!ops.isEmpty() && ops.peek() != "(") {
                    val top = ops.peek()
                    val p1 = prec[token] ?: 0
                    val p2 = prec[top] ?: 0
                    if (p1 <= p2) {
                        output.add(ops.pop())
                    } else break
                }
                ops.push(token)
            }
        }
        while (!ops.isEmpty()) {
            val op = ops.pop()
            if (op == "(" || op == ")") throw IllegalArgumentException("Mismatched parentheses")
            output.add(op)
        }

        val stack = Stack<Double>()
        for (t in output) {
            val n = t.toDoubleOrNull()
            if (n != null) {
                stack.push(n)
            } else {
                val b = stack.pop()
                val a = if (stack.isEmpty()) 0.0 else stack.pop()
                val res = when (t) {
                    "+" -> a + b
                    "-" -> a - b
                    "*" -> a * b
                    "/" -> a / b
                    "%" -> a % b
                    else -> throw IllegalArgumentException("Invalid operator: $t")
                }
                stack.push(res)
            }
        }
        if (stack.size != 1) throw IllegalArgumentException("Invalid expression")
        return stack.pop()
    }
    private fun formatResult(result: Double): String {
        return if (result % 1.0 == 0.0) result.toLong().toString()
        else String.format("%.8f", result)
            .replace(Regex("0+$"), "")
            .replace(Regex("\\.$"), "")
    }
}