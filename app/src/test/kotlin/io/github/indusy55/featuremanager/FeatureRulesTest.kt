package io.github.indusy55.featuremanager

import io.github.indusy55.featuremanager.xposed.applyFeatureRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class FeatureRulesTest {
    private data class Feature(val name: String?, val version: Int = 0, val reqGlEsVersion: Int = 0)

    @Test
    fun emptyRulesReturnOriginalArray() {
        val source = arrayOf(Feature(null, reqGlEsVersion = 0x00030002), Feature("camera"))

        val result = applyFeatureRules(source, emptySet(), emptySet(), Feature::name) { Feature(it) }

        assertSame(source, result)
    }

    @Test
    fun namedOverridesPreserveGlEsAndExistingFeatureMetadata() {
        val gl = Feature(null, reqGlEsVersion = 0x00030002)
        val camera = Feature("camera", version = 2)
        val source = arrayOf(Feature("watch"), gl, camera, Feature("camera", version = 1))

        val result = applyFeatureRules(
            source,
            add = setOf("tv", "camera", "pc"),
            remove = setOf("watch"),
            nameOf = Feature::name
        ) { Feature(it) }

        assertSame(gl, result[0])
        assertSame(camera, result[1])
        assertEquals(listOf(gl, camera, source[3], Feature("pc"), Feature("tv")), result.toList())
    }
}
