package com.alextos.thousand.domain.service

interface DiceHapticsService {
    fun play(pattern: DiceHapticPattern)

    fun cancel()
}

data class DiceHapticPhase(
    val activeMs: Long,
    val pauseMs: Long,
    val pulses: Int,
    val intensity: Float,
)

enum class DiceHapticPattern(vararg val phases: DiceHapticPhase) {
    Roll(
        DiceHapticPhase(activeMs = 18, pauseMs = 32, pulses = 5, intensity = 0.35f),
        DiceHapticPhase(activeMs = 22, pauseMs = 40, pulses = 4, intensity = 0.47f),
        DiceHapticPhase(activeMs = 30, pauseMs = 53, pulses = 3, intensity = 0.63f),
        DiceHapticPhase(activeMs = 45, pauseMs = 80, pulses = 2, intensity = 0.78f),
        DiceHapticPhase(activeMs = 70, pauseMs = 180, pulses = 1, intensity = 1.00f),
    ),
    Score(
        DiceHapticPhase(activeMs = 14, pauseMs = 54, pulses = 1, intensity = 0.30f),
        DiceHapticPhase(activeMs = 22, pauseMs = 0, pulses = 1, intensity = 0.52f),
    ),
    Victory(
        DiceHapticPhase(activeMs = 18, pauseMs = 60, pulses = 1, intensity = 0.35f),
        DiceHapticPhase(activeMs = 25, pauseMs = 85, pulses = 1, intensity = 0.55f),
        DiceHapticPhase(activeMs = 44, pauseMs = 0, pulses = 1, intensity = 0.80f),
    ),
    Defeat(
        DiceHapticPhase(activeMs = 42, pauseMs = 105, pulses = 1, intensity = 0.55f),
        DiceHapticPhase(activeMs = 28, pauseMs = 0, pulses = 1, intensity = 0.30f),
    ),
}
