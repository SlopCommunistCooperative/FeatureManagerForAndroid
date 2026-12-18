package io.github.indusy55.featuremanager.xposed

internal inline fun <reified T> applyFeatureRules(
    source: Array<T>,
    add: Set<String>,
    remove: Set<String>,
    nameOf: (T) -> String?,
    create: (String) -> T
): Array<T> {
    if (add.isEmpty() && remove.isEmpty()) return source

    val missing = add.toMutableSet()
    val result = ArrayList<T>(source.size + add.size)
    for (feature in source) {
        // A null name carries the OpenGL ES version and cannot match a named rule.
        val name = nameOf(feature)
        if (name != null) {
            if (name in remove) continue
            missing.remove(name)
        }
        result.add(feature)
    }
    missing.sorted().mapTo(result, create)
    return result.toTypedArray()
}
