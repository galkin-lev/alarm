package mob.alarm.solupp.features.common.util

import androidx.compose.runtime.saveable.Saver

/**
 * A [Saver] for `Set<Long>` that converts it to a `List<Long>` for saving
 * and back to a `Set<Long>` for restoration.
 */
val setLongSaver: Saver<Set<Long>, Any> = Saver(
    save = { it.toList() },
    restore = { (it as? List<*>)?.filterIsInstance<Long>()?.toSet() ?: emptySet() }
)

/**
 * A [Saver] for `List<Float>` that converts it to a `FloatArray` for saving
 * and back to a `List<Float>` for restoration.
 */
val listFloatSaver: Saver<List<Float>, Any> = Saver(
    save = { it.toFloatArray() },
    restore = { (it as? FloatArray)?.toList() ?: emptyList() }
)
