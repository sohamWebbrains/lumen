package com.lumen.music.feature.about

import android.content.Context
import com.lumen.music.R
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

data class LicenseText(
    val name: String,
    val url: String?,
    val content: String?,
)

data class LicenseProject(
    val name: String,
    val version: String? = null,
    val website: String? = null,
    val licenses: List<LicenseText> = emptyList(),
    val parts: List<String> = emptyList(),
)

fun interface LicenseCatalog {
    suspend fun projects(): List<LicenseProject>
}

class GeneratedLicenseCatalog(
    private val context: Context,
    private val io: CoroutineDispatcher,
) : LicenseCatalog {
    override suspend fun projects(): List<LicenseProject> =
        withContext(io) {
            val libraries =
                Libs
                    .Builder()
                    .withJson(raw(R.raw.aboutlibraries))
                    .build()
                    .libraries
            val generated = LicenseProjects.withKnownLicenses(LicenseProjects.group(libraries))
            LicenseProjects.ordered(generated + bundledAssets(generated))
        }

    private fun bundledAssets(generated: List<LicenseProject>): List<LicenseProject> =
        listOf(
            LicenseProject(
                name = "Poppins font",
                website = "https://github.com/itfoundry/Poppins",
                licenses = listOf(LicenseText("SIL Open Font License 1.1", "https://openfontlicense.org", raw(R.raw.poppins_license))),
            ),
            LicenseProject(
                name = "Material Symbols icons",
                website = "https://github.com/google/material-design-icons",
                licenses = listOf(LicenseProjects.apache(generated)),
            ),
        )

    private fun raw(id: Int): String =
        context.resources
            .openRawResource(id)
            .bufferedReader()
            .use { it.readText() }
}

object LicenseProjects {
    private const val APACHE = "Apache License 2.0"
    private val ApacheWithoutMetadata = setOf("nanojson")
    private val Featured = listOf("AndroidX Media3", "Kotlin", "OkHttp")

    private val Families =
        listOf(
            "androidx.compose" to "Jetpack Compose",
            "androidx.media3" to "AndroidX Media3",
            "org.jetbrains.kotlinx" to "Kotlinx libraries",
            "org.jetbrains.kotlin" to "Kotlin",
            "org.jetbrains.compose" to "Compose Multiplatform",
            "org.jetbrains.androidx" to "JetBrains AndroidX",
            "com.squareup.okhttp3" to "OkHttp",
            "com.squareup.okio" to "Okio",
            "com.squareup.retrofit2" to "Retrofit",
            "com.google.dagger" to "Dagger and Hilt",
            "com.google.guava" to "Guava",
            "io.coil-kt" to "Coil",
            "dev.chrisbanes.haze" to "Haze",
            "com.mikepenz" to "AboutLibraries",
        )

    private val LicenseNames =
        mapOf(
            "Apache-2.0" to APACHE,
            "MIT" to "MIT License",
            "BSD-3-Clause" to "BSD 3-Clause License",
            "MPL-2.0" to "Mozilla Public License 2.0",
            "GPL-3.0-or-later" to "GNU GPL 3.0 or later",
        )

    fun group(libraries: List<Library>): List<LicenseProject> =
        libraries
            .groupBy { familyOf(it.uniqueId.substringBefore(':')) ?: it.name }
            .map { (name, members) ->
                LicenseProject(
                    name = name,
                    version = members.mapNotNull { it.artifactVersion }.distinct().singleOrNull(),
                    website = members.firstNotNullOfOrNull { it.website?.takeIf(::isWebLink) },
                    licenses = members.flatMap(::licensesOf).distinctBy { it.name },
                    parts = if (members.size > 1) members.map { it.uniqueId }.sorted() else emptyList(),
                )
            }

    fun apache(projects: List<LicenseProject>): LicenseText =
        projects.flatMap { it.licenses }.firstOrNull { it.name == APACHE }
            ?: LicenseText(APACHE, "https://www.apache.org/licenses/LICENSE-2.0", null)

    fun withKnownLicenses(projects: List<LicenseProject>): List<LicenseProject> =
        projects.map { project ->
            if (project.licenses.isEmpty() && project.name in ApacheWithoutMetadata) {
                project.copy(licenses = listOf(apache(projects)))
            } else {
                project
            }
        }

    fun ordered(projects: List<LicenseProject>): List<LicenseProject> {
        val featured = Featured.mapNotNull { name -> projects.firstOrNull { it.name == name } }
        return featured + (projects - featured.toSet()).sortedBy { it.name.lowercase() }
    }

    fun familyOf(group: String): String? {
        val known = Families.firstOrNull { (prefix, _) -> group == prefix || group.startsWith("$prefix.") }
        if (known != null) return known.second
        val androidx = group.removePrefix("androidx.").takeIf { it != group } ?: return null
        return "AndroidX ${androidx.substringBefore('.').replaceFirstChar(Char::uppercase)}"
    }

    private fun licensesOf(library: Library): List<LicenseText> =
        library.licenses.map { license ->
            LicenseText(
                name = LicenseNames[license.spdxId] ?: license.name,
                url = license.url?.takeIf(::isWebLink),
                content = license.licenseContent?.takeIf(String::isNotBlank),
            )
        }

    private fun isWebLink(url: String): Boolean = url.startsWith("https://") || url.startsWith("http://")
}
