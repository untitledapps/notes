package app.untitlednotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Part of the app's texts are the kit's: a language added to the app alone would leave those in English. */
class TranslationsTest {
    private val app = File("src/main/res")
    private val kit = listOf("../../Untitled Kit", "../kit").map { File(it, "ui/src/main/res") }.first { it.isDirectory }

    private fun languages(res: File) = res.listFiles { f -> File(f, "strings.xml").isFile }!!.map { it.name }.filter { it != "values" }.toSet()

    private fun names(file: File) = Regex("""<(?:string|plurals) name="([^"]+)"(?![^>]*translatable="false")""").findAll(file.readText()).map { it.groupValues[1] }.toSet()

    @Test fun theKitSpeaksEveryLanguageOfTheApp() {
        assertTrue("French at least", "values-fr" in languages(app))
        assertEquals("languages missing in Untitled Kit", emptySet<String>(), languages(app) - languages(kit))
    }

    @Test fun everyLanguageIsComplete() {
        for (res in listOf(app, kit)) {
            val all = names(File(res, "values/strings.xml"))
            assertTrue(all.size > 20)
            for (l in languages(res)) assertEquals("$l in $res", emptySet<String>(), all - names(File(res, "$l/strings.xml")))
        }
    }
}
