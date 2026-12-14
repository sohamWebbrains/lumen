package com.lumen.music.feature.about

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LicenseCatalogTest {
    private val projects =
        runBlocking { GeneratedLicenseCatalog(ApplicationProvider.getApplicationContext(), Dispatchers.Unconfined).projects() }

    private fun project(name: String) = projects.single { it.name == name }

    @Test
    fun given_generatedList_when_loaded_then_featuredProjectsComeFirstAndNamesAreUnique() {
        val names = projects.map { it.name }

        assertThat(names.take(3)).containsExactly("AndroidX Media3", "Kotlin", "OkHttp").inOrder()
        assertThat(names).containsNoDuplicates()
        assertThat(names.drop(3).map { it.lowercase() }).isInOrder()
    }

    @Test
    fun given_mainProjects_when_loaded_then_carryTheirFullLicenseText() {
        listOf("AndroidX Media3", "Kotlin", "OkHttp", "Coil", "Haze").forEach { name ->
            val license = project(name).licenses.first()
            assertThat(license.name).isEqualTo("Apache License 2.0")
            assertThat(license.content).contains("TERMS AND CONDITIONS")
        }
    }

    @Test
    fun given_bundledFontAndIcons_when_loaded_then_theyAreCreditedToo() {
        assertThat(
            project("Poppins font").licenses.single().content,
        ).contains("Copyright 2020 The Poppins Project Authors")
        assertThat(
            project("Material Symbols icons").licenses.single().content,
        ).contains("Apache License")
    }

    @Test
    fun given_everyProject_when_loaded_then_hasALicense() {
        assertThat(projects.filter { it.licenses.isEmpty() }.map { it.name }).isEmpty()
        assertThat(projects.any { project -> project.licenses.any { it.name == "GNU GPL 3.0 or later" } }).isTrue()
    }

    @Test
    fun given_groupIds_when_named_then_familiesAreMerged() {
        assertThat(LicenseProjects.familyOf("androidx.compose.ui")).isEqualTo("Jetpack Compose")
        assertThat(LicenseProjects.familyOf("org.jetbrains.kotlinx")).isEqualTo("Kotlinx libraries")
        assertThat(LicenseProjects.familyOf("org.jetbrains.kotlin")).isEqualTo("Kotlin")
        assertThat(LicenseProjects.familyOf("androidx.arch.core")).isEqualTo("AndroidX Arch")
        assertThat(LicenseProjects.familyOf("sh.calvin.reorderable")).isNull()
    }
}
