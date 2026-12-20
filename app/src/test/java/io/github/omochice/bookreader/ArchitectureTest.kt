package io.github.omochice.bookreader

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

class ArchitectureTest {
    private val production = Konsist.scopeFromProduction()

    @Test
    fun `data does not depend on the UI`() {
        // The entry points in the root package wire every layer together, so they are left out.
        production
            .slice { it.packagee?.name != "io.github.omochice.bookreader" }
            .assertArchitecture {
                val data = Layer("Data", "io.github.omochice.bookreader.data..")
                val library = Layer("Library", "io.github.omochice.bookreader.library..")

                library.dependsOn(data)
                data.dependsOnNothing()
            }
    }

    @Test
    fun `the shelf reaches storage only through the repository`() {
        production.files
            .filter {
                it.packagee?.name?.startsWith("io.github.omochice.bookreader.library") == true
            }
            .assertFalse { file ->
                file.imports.any { it.name.startsWith("androidx.room") || it.name.endsWith("Dao") }
            }
    }

    @Test
    fun `the shelf never opens a publication`() {
        production.files
            .filter {
                it.packagee?.name?.startsWith("io.github.omochice.bookreader.library") == true
            }
            .assertFalse { file -> file.imports.any { it.name.startsWith("org.readium") } }
    }
}
