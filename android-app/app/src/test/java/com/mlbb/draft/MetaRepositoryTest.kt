package com.mlbb.draft

import com.mlbb.draft.data.MetaJsonValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetaRepositoryTest {
    @Test
    fun validMetaJsonPassesValidationAndExtractsPatch() {
        val json = """
            {
              "schema_version": "1.2.0",
              "patch_version": "1.9.32",
              "heroes": [{ "id": 102, "name": "Khufra" }]
            }
        """.trimIndent()

        assertTrue(MetaJsonValidator.isValidMetaJson(json))
        assertEquals("1.9.32", MetaJsonValidator.extractPatchVersion(json))
    }

    @Test
    fun emptyHeroesOrBrokenJsonFailsValidation() {
        assertFalse(MetaJsonValidator.isValidMetaJson("""{"schema_version":"1.2.0","heroes":[]}"""))
        assertFalse(MetaJsonValidator.isValidMetaJson("not-json"))
    }
}
