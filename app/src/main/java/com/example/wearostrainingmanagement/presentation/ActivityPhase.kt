package com.example.wearostrainingmanagement.presentation

enum class ActivityPhase {
    IDLE,     // Timer is reset or not yet configured for sets/rest
    REST,     // Currently in a rest interval
    COMPLETED // All sets and rests have been completed
}
