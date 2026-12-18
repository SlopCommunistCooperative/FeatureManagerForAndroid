package io.github.indusy55.featuremanager.ui.components

import androidx.compose.runtime.saveable.Saver
import io.github.indusy55.featuremanager.data.Decision

private const val RULE_SEPARATOR = '\u001F'
private const val PRESENT_MARKER = "present"

private fun decodeDecisionList(encoded: List<String>): Map<String, Decision> {
    val result = LinkedHashMap<String, Decision>()
    for (raw in encoded) {
        val index = raw.lastIndexOf(RULE_SEPARATOR)
        if (index <= 0) continue
        val feature = raw.substring(0, index)
        val decision = runCatching { Decision.valueOf(raw.substring(index + 1)) }
            .getOrDefault(Decision.DEFAULT)
        if (decision != Decision.DEFAULT) {
            result[feature] = decision
        }
    }
    return result
}

private fun encodeDecisionList(rules: Map<String, Decision>): List<String> =
    rules.map { "${it.key}$RULE_SEPARATOR${it.value.name}" }

val DecisionMapSaver: Saver<Map<String, Decision>, ArrayList<String>> = Saver(
    save = { rules -> ArrayList(encodeDecisionList(rules)) },
    restore = { encoded -> decodeDecisionList(encoded) }
)

val NullableDecisionMapSaver: Saver<Map<String, Decision>?, ArrayList<String>> = Saver(
    save = { rules ->
        ArrayList<String>().apply {
            if (rules != null) {
                add(PRESENT_MARKER)
                addAll(encodeDecisionList(rules))
            }
        }
    },
    restore = { encoded ->
        if (encoded.firstOrNull() != PRESENT_MARKER) null else decodeDecisionList(encoded.drop(1))
    }
)

val StringSetSaver: Saver<Set<String>, ArrayList<String>> = Saver(
    save = { values -> ArrayList(values) },
    restore = { encoded -> encoded.toSet() }
)

val StringMapSaver: Saver<Map<String, String>, ArrayList<String>> = Saver(
    save = { map ->
        ArrayList<String>(map.size * 2).apply {
            for ((key, value) in map) {
                add(key)
                add(value)
            }
        }
    },
    restore = { encoded ->
        LinkedHashMap<String, String>().apply {
            var index = 0
            while (index + 1 < encoded.size) {
                put(encoded[index], encoded[index + 1])
                index += 2
            }
        }
    }
)

val StringListSaver: Saver<List<String>, ArrayList<String>> = Saver(
    save = { values -> ArrayList(values) },
    restore = { encoded -> encoded.toList() }
)
