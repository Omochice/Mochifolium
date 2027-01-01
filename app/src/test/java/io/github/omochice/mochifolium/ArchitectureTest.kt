package io.github.omochice.mochifolium

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

class ArchitectureTest {
    private val production = Konsist.scopeFromProduction()

    @Test
    fun `names of other packages are written out only in imports`() {
        // The other rules look only at imports, which a name written out in the code gets around.
        production.files.assertFalse { file ->
            file.text
                .lineSequence()
                .filterNot { it.startsWith("import ") || it.startsWith("package ") }
                .any { line -> WATCHED_PACKAGES.any { "$it." in line } }
        }
    }

    @Test
    fun `each package imports only the packages allowed for it`() {
        // Konsist 0.18 treats assertArchitecture dependsOn as a permission, not an exclusive list.
        // An import of an unlisted layer would pass there, so the allowed sets are checked here.
        production.files
            .filter { layerOf(it.packagee?.name) != null }
            .assertFalse { file ->
                val own = layerOf(file.packagee?.name)
                file.imports
                    .mapNotNull { layerOf(it.name) }
                    .any { it != own && it !in ALLOWED_DEPENDENCIES.getValue(own) }
            }
    }

    @Test
    fun `no package knows the code that assembles the app`() {
        production.files
            .filter { layerOf(it.packagee?.name) != null }
            .assertFalse { file ->
                file.imports.any {
                    it.name.substringBeforeLast('.') == ROOT && it.name != "$ROOT.R"
                }
            }
    }

    @Test
    fun `screens reach storage only through the repository`() {
        filesIn("shelf", "reader").assertFalse { file ->
            file.imports.any { it.name.startsWith("androidx.room") || it.name.endsWith("Dao") }
        }
    }

    @Test
    fun `only the reader knows the library that displays books`() {
        production.files
            .filter { layerOf(it.packagee?.name) != "reader" }
            .assertFalse { file -> file.imports.any { it.name.startsWith("org.readium") } }
    }

    @Test
    fun `only the data package sees how a book is stored`() {
        production.files
            .filter { layerOf(it.packagee?.name) != "data" }
            .assertFalse { file -> file.imports.any { it.name == "$ROOT.data.BookEntity" } }
    }

    private fun filesIn(vararg layers: String): List<KoFileDeclaration> =
        production.files.filter { layerOf(it.packagee?.name) in layers }

    private companion object {
        const val ROOT = "io.github.omochice.mochifolium"

        /** The packages whose use the rules limit. */
        val WATCHED_PACKAGES = listOf(ROOT, "androidx.room", "org.readium")

        /**
         * The packages each package may import.
         *
         * The root package holds entry points that wire everything together, so it is not listed.
         */
        val ALLOWED_DEPENDENCIES: Map<String?, Set<String>> =
            mapOf(
                "book" to emptySet(),
                "data" to setOf("book", "reader", "shelf", "smb"),
                "reader" to setOf("book", "theme"),
                "shelf" to setOf("book"),
                "smb" to setOf("book", "theme"),
                "theme" to emptySet(),
            )

        /** @return the top-level package under [ROOT] that [name] belongs to, if it is listed. */
        fun layerOf(name: String?): String? =
            name
                ?.takeIf { it.startsWith("$ROOT.") }
                ?.removePrefix("$ROOT.")
                ?.substringBefore('.')
                ?.takeIf { it in ALLOWED_DEPENDENCIES }
    }
}
