package com.agusbrunero.routinetracker.core.model

enum class RatingLevel(val score: Int) {
    GREAT(5),
    GOOD(4),
    AVERAGE(3),
    BAD(2),
    AWFUL(1);

    companion object {
        fun fromScore(score: Int): RatingLevel? {
            return entries.find { it.score == score }
        }
    }
}
