package com.example.arithmeticapp

import kotlin.random.Random

data class Question(val a: Int, val op: Char, val b: Int) {
    val answer: Int = when (op) {
        '+' -> a + b
        '-' -> a - b
        '*' -> a * b
        else -> a / b
    }

    val text: String
        get() {
            val symbol = when (op) {
                '-' -> '−'
                '*' -> '×'
                '/' -> '÷'
                else -> op
            }
            return "$a $symbol $b = ?"
        }
}

fun generateQuestions(count: Int = 10): List<Question> = List(count) {
    when (Random.nextInt(4)) {
        0 -> Question(Random.nextInt(0, 13), '+', Random.nextInt(0, 13))
        1 -> {
            val a = Random.nextInt(0, 13)
            Question(a, '-', Random.nextInt(0, a + 1))
        }
        2 -> Question(Random.nextInt(0, 13), '*', Random.nextInt(0, 13))
        else -> {
            val b = Random.nextInt(1, 13)
            Question(b * Random.nextInt(0, 13), '/', b)
        }
    }
}
