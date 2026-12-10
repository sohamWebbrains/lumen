package com.lumen.music.core.motion

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable

object LumenSprings {
    fun <T> bubble(): SpringSpec<T> = spring(dampingRatio = 0.45f, stiffness = 380f)

    fun <T> stretch(): SpringSpec<T> = spring(dampingRatio = 0.55f, stiffness = 260f)

    fun <T> morph(): SpringSpec<T> = spring(dampingRatio = 0.7f, stiffness = 200f)

    fun <T> settle(): SpringSpec<T> = spring(dampingRatio = 0.82f, stiffness = 500f)

    fun <T> snappy(): SpringSpec<T> = spring(dampingRatio = 0.9f, stiffness = 1200f)

    fun <T> leadingEdge(): SpringSpec<T> = spring(dampingRatio = 0.72f, stiffness = 900f)

    fun <T> trailingEdge(): SpringSpec<T> = spring(dampingRatio = 0.78f, stiffness = 280f)
}

@Immutable
class LumenMotion(
    val reduceMotion: Boolean,
) {
    fun <T> bubble(): SpringSpec<T> = if (reduceMotion) LumenSprings.snappy() else LumenSprings.bubble()

    fun <T> stretch(): SpringSpec<T> = if (reduceMotion) LumenSprings.snappy() else LumenSprings.stretch()

    fun <T> morph(): SpringSpec<T> = if (reduceMotion) LumenSprings.snappy() else LumenSprings.morph()

    fun <T> settle(): SpringSpec<T> = if (reduceMotion) LumenSprings.snappy() else LumenSprings.settle()

    fun <T> snappy(): SpringSpec<T> = LumenSprings.snappy()

    fun <T> leadingEdge(): SpringSpec<T> = if (reduceMotion) LumenSprings.snappy() else LumenSprings.leadingEdge()

    fun <T> trailingEdge(): SpringSpec<T> = if (reduceMotion) LumenSprings.snappy() else LumenSprings.trailingEdge()

    override fun equals(other: Any?): Boolean = other is LumenMotion && other.reduceMotion == reduceMotion

    override fun hashCode(): Int = reduceMotion.hashCode()
}
