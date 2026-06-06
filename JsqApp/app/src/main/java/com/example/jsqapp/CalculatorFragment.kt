package com.example.jsqapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import java.math.BigDecimal
import java.math.RoundingMode

class CalculatorFragment : Fragment() {

    private lateinit var tvDisplay: TextView
    private var currentInput = "0"
    private var previousValue: Double? = null
    private var pendingOperator: String? = null
    private var justEvaluated = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_calculator, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        tvDisplay = view.findViewById(R.id.tvDisplay)
        updateDisplay()

        val buttonIds = listOf(
            R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
            R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9,
            R.id.btnDot, R.id.btnPlus, R.id.btnMinus, R.id.btnMultiply,
            R.id.btnDivide, R.id.btnPercent, R.id.btnAC, R.id.btnBack,
            R.id.btnEqual, R.id.btnExit
        )

        buttonIds.forEach { id ->
            view.findViewById<Button>(id).setOnClickListener { onButtonClick(it as Button) }
        }
    }

    private fun onButtonClick(button: Button) {
        when (button.id) {
            R.id.btnAC -> clearAll()
            R.id.btnBack -> backspace()
            R.id.btnExit -> requireActivity().finish()
            R.id.btnEqual -> evaluate()
            R.id.btnPlus, R.id.btnMinus, R.id.btnMultiply, R.id.btnDivide -> setOperator(button.text.toString())
            R.id.btnPercent -> applyPercent()
            else -> appendInput(button.text.toString())
        }
    }

    private fun clearAll() {
        currentInput = "0"
        previousValue = null
        pendingOperator = null
        justEvaluated = false
        updateDisplay()
    }

    private fun backspace() {
        currentInput = if (currentInput.length > 1) {
            currentInput.dropLast(1)
        } else {
            "0"
        }
        updateDisplay()
    }

    private fun appendInput(value: String) {
        if (justEvaluated && value != ".") {
            currentInput = "0"
            justEvaluated = false
        }
        if (value == "." && currentInput.contains(".")) return
        currentInput = if (currentInput == "0" && value != ".") {
            value
        } else {
            currentInput + value
        }
        updateDisplay()
    }

    private fun setOperator(operator: String) {
        val currentValue = currentInput.toDoubleOrNull() ?: return
        if (previousValue != null && pendingOperator != null && !justEvaluated) {
            evaluateIntermediate()
        } else {
            previousValue = currentValue
        }
        pendingOperator = operator
        justEvaluated = false
        currentInput = "0"
        tvDisplay.text = formatNumber(previousValue!!) + operator
    }

    private fun applyPercent() {
        val value = currentInput.toDoubleOrNull() ?: return
        currentInput = formatNumber(value / 100.0)
        updateDisplay()
    }

    private fun evaluate() {
        if (previousValue == null || pendingOperator == null) return
        evaluateIntermediate()
        pendingOperator = null
        justEvaluated = true
        updateDisplay()
    }

    private fun evaluateIntermediate() {
        val first = previousValue ?: return
        val second = currentInput.toDoubleOrNull() ?: return
        val result = when (pendingOperator) {
            "+" -> first + second
            "-" -> first - second
            "×" -> first * second
            "÷" -> if (second != 0.0) first / second else Double.NaN
            else -> second
        }
        currentInput = if (result.isNaN()) "错误" else formatNumber(result)
        previousValue = if (result.isNaN()) null else result
    }

    private fun formatNumber(value: Double): String {
        return BigDecimal.valueOf(value)
            .setScale(6, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    private fun updateDisplay() {
        tvDisplay.text = currentInput
    }
}
