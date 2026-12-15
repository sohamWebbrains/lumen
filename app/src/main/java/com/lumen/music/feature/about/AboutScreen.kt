package com.lumen.music.feature.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.BuildConfig
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.LumenLogotype
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassPill
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.feature.settings.SettingsHeader
import com.lumen.music.feature.settings.SettingsSection
import com.lumen.music.feature.settings.SettingsSide
import com.lumen.music.feature.shell.LocalBottomChromePadding

object AboutTags {
    const val SCREEN = "about"
    const val VERSION = "about_version"
    const val LIST = "about_list"
    const val MADE = "about_made"
    const val LICENSE_SHEET = "about_license_sheet"

    fun project(name: String) = "about_project_$name"

    fun service(name: String) = "about_service_$name"
}

data class AppVersion(
    val name: String = BuildConfig.VERSION_NAME,
    val code: Int = BuildConfig.VERSION_CODE,
)

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AboutViewModel = hiltViewModel(),
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    AboutContent(
        projects = projects,
        version = AppVersion(),
        onBack = onBack,
        onProject = { project -> overlays.showSheet(scrollable = false) { LicenseContent(project) } },
        modifier = modifier,
    )
}

@Composable
fun AboutContent(
    projects: List<LicenseProject>,
    version: AppVersion,
    onBack: () -> Unit,
    onProject: (LicenseProject) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier.fillMaxSize().statusBarsPadding().testTag(AboutTags.SCREEN),
        contentPadding =
            PaddingValues(
                start = SettingsSide,
                end = SettingsSide,
                bottom = LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap,
            ),
    ) {
        item { SettingsHeader(stringResource(R.string.about_eyebrow), stringResource(R.string.about_title), onBack) }
        item { Brand(version) }
        item { CreditsCard() }
        item { SettingsSection(stringResource(R.string.about_licenses)) }
        items(projects, key = { it.name }) { project -> ProjectRow(project, onClick = { onProject(project) }) }
        item { MadeForLearning() }
    }
}

@Composable
private fun Brand(version: AppVersion) {
    val colors = LumenTheme.colors
    Column(Modifier.fillMaxWidth().padding(top = ORB_TOP), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painterResource(R.drawable.lumen_orb),
            contentDescription = null,
            modifier =
                Modifier
                    .size(ORB)
                    .drawBehind {
                        val radius = size.minDimension * GLOW_SCALE
                        drawCircle(
                            Brush.radialGradient(
                                listOf(colors.accent.copy(alpha = GLOW_ALPHA), Color.Transparent),
                                center = center,
                                radius = radius,
                            ),
                            radius = radius,
                        )
                    },
        )
        Spacer(Modifier.height(LOGO_TOP))
        LumenLogotype(Modifier.width(LOGO_WIDTH))
        Text(
            stringResource(R.string.about_version, version.name, version.code),
            style = LumenTheme.typography.body,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = VERSION_TOP, bottom = VERSION_BOTTOM).testTag(AboutTags.VERSION),
        )
    }
}

@Composable
private fun CreditsCard() {
    val colors = LumenTheme.colors
    val links = LocalUriHandler.current
    GlassSurface(Modifier.fillMaxWidth(), shape = LumenTheme.shapes.lg, tone = GlassTone.Regular) {
        Column(Modifier.padding(CARD_PADDING)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(LumenIcons.GraphicEq, contentDescription = null, tint = colors.eyebrow, modifier = Modifier.size(ICON))
                Spacer(Modifier.width(ICON_GAP))
                Text(
                    stringResource(R.string.about_credits),
                    style = LumenTheme.typography.rowTitle.copy(fontSize = CARD_TITLE.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Text(
                stringResource(R.string.about_credits_body),
                style = LumenTheme.typography.body,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = BODY_TOP),
            )
            FlowRow(
                Modifier.padding(top = LINKS_TOP),
                horizontalArrangement = Arrangement.spacedBy(LINK_GAP),
                verticalArrangement = Arrangement.spacedBy(LINK_GAP),
            ) {
                MusicServices.forEach { (name, url) ->
                    GlassPill(name, { links.open(url) }, Modifier.testTag(AboutTags.service(name)), height = LINK_HEIGHT)
                }
            }
            Text(
                stringResource(R.string.about_credits_note),
                style = LumenTheme.typography.caption,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = LINKS_TOP),
            )
        }
    }
}

@Composable
private fun ProjectRow(
    project: LicenseProject,
    onClick: () -> Unit,
) {
    val colors = LumenTheme.colors
    GlassCard(
        Modifier.padding(bottom = ROW_GAP).fillMaxWidth().testTag(AboutTags.project(project.name)),
        onClick = onClick,
        shape = LumenTheme.shapes.md,
    ) {
        Row(Modifier.padding(horizontal = ROW_SIDE, vertical = ROW_PADDING), verticalAlignment = Alignment.CenterVertically) {
            Icon(project.icon(), contentDescription = null, tint = colors.eyebrow, modifier = Modifier.size(ROW_ICON))
            Spacer(Modifier.width(ICON_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    project.name,
                    style = LumenTheme.typography.rowTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    project.licenseNames() ?: stringResource(R.string.about_license_unknown),
                    style = LumenTheme.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(LumenIcons.ChevronRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(CHEVRON))
        }
    }
}

@Composable
private fun MadeForLearning() {
    Box(Modifier.fillMaxWidth().padding(top = MADE_TOP), contentAlignment = Alignment.Center) {
        GlassSurface(Modifier.testTag(AboutTags.MADE), shape = LumenTheme.shapes.pill, tone = GlassTone.Thin) {
            Row(Modifier.padding(horizontal = MADE_SIDE, vertical = MADE_PADDING), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    LumenIcons.Favorite,
                    contentDescription = null,
                    tint = LumenTheme.colors.textPrimary,
                    modifier = Modifier.size(MADE_ICON),
                )
                Spacer(Modifier.width(LINK_GAP))
                Text(stringResource(R.string.about_made), style = LumenTheme.typography.bodyStrong, color = LumenTheme.colors.textPrimary)
            }
        }
    }
}

@Composable
fun LicenseContent(project: LicenseProject) {
    val colors = LumenTheme.colors
    val links = LocalUriHandler.current
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SHEET_PADDING)
            .padding(bottom = SHEET_PADDING)
            .testTag(AboutTags.LICENSE_SHEET),
    ) {
        Text(
            project.name,
            style = LumenTheme.typography.bigTitle.copy(fontSize = SHEET_TITLE.sp),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        project.version?.let {
            Text(stringResource(R.string.about_license_version, it), style = LumenTheme.typography.body, color = colors.textSecondary)
        }
        project.website?.let {
            GlassPill(
                stringResource(R.string.about_license_website),
                { links.open(it) },
                Modifier.padding(top = LINKS_TOP),
            )
        }
        if (project.parts.isNotEmpty()) {
            EyebrowText(stringResource(R.string.about_license_parts), Modifier.padding(top = SHEET_GAP, bottom = BODY_TOP))
            Text(project.parts.joinToString("\n"), style = LumenTheme.typography.caption, color = colors.textSecondary)
        }
        if (project.licenses.isEmpty()) {
            Text(
                stringResource(R.string.about_license_unknown),
                style = LumenTheme.typography.body,
                color = colors.textSecondary,
                modifier = Modifier.padding(top = SHEET_GAP),
            )
        }
        project.licenses.forEach { license ->
            EyebrowText(license.name, Modifier.padding(top = SHEET_GAP, bottom = BODY_TOP))
            val content = license.content
            if (content != null) {
                Text(content, style = LumenTheme.typography.caption, color = colors.textSecondary)
            } else if (license.url != null) {
                GlassPill(license.url, { links.open(license.url) })
            }
        }
    }
}

private fun LicenseProject.licenseNames(): String? = licenses.joinToString { it.name }.ifEmpty { null }

@Composable
private fun LicenseProject.icon(): ImageVector =
    when (name) {
        "AndroidX Media3" -> LumenIcons.PlayArrowFilled
        "OkHttp", "Okio", "Retrofit" -> LumenIcons.Link
        else -> LumenIcons.Description
    }

private fun UriHandler.open(url: String) {
    runCatching { openUri(url) }
}

private val MusicServices =
    listOf(
        "Audius" to "https://audius.co",
        "Jamendo" to "https://www.jamendo.com",
        "JioSaavn" to "https://www.jiosaavn.com",
        "YouTube Music" to "https://music.youtube.com",
    )
private const val CARD_TITLE = 17
private const val SHEET_TITLE = 24
private const val GLOW_SCALE = 0.85f
private const val GLOW_ALPHA = 0.35f
private val ORB_TOP = 2.dp
private val ORB = 136.dp
private val LOGO_TOP = 12.dp
private val LOGO_WIDTH = 100.dp
private val VERSION_TOP = 16.dp
private val VERSION_BOTTOM = 34.dp
private val CARD_PADDING = 17.dp
private val ICON = 22.dp
private val ICON_GAP = 14.dp
private val BODY_TOP = 8.dp
private val LINKS_TOP = 14.dp
private val LINK_GAP = 8.dp
private val LINK_HEIGHT = 36.dp
private val ROW_GAP = 9.dp
private val ROW_SIDE = 14.dp
private val ROW_PADDING = 8.dp
private val ROW_ICON = 18.dp
private val CHEVRON = 18.dp
private val MADE_TOP = 28.dp
private val MADE_SIDE = 22.dp
private val MADE_PADDING = 9.dp
private val MADE_ICON = 15.dp
private val SHEET_PADDING = 22.dp
private val SHEET_GAP = 22.dp
