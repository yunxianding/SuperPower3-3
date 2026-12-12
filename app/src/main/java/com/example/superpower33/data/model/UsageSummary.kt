package com.example.superpower33.data.model

enum class SummaryPeriod {
    DAILY,
    MONTHLY,
    YEARLY
}

data class UsageSummaryPoint(
    val label: String,
    val secondsUsed: Int
)