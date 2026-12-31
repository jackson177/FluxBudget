package com.flux.budget

import kotlin.math.abs
import kotlin.math.sin

// Flux Weather Dock's geometry: 64dp at rest, up to 80dp while sliding.
internal fun fluxPillWidth(position: Float) = 64f + 16f * abs(sin(position * Math.PI)).toFloat()
internal fun fluxCoversTab(position: Float, index: Int, slot: Float): Boolean {
    val distance = abs(position-index)
    return distance < .5f && distance * slot <= fluxPillWidth(position)/2
}
