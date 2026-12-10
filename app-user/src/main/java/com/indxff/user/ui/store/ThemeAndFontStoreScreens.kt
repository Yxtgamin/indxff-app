package com.indxff.user.ui.store

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indxff.core.model.ThemePreset
import com.indxff.core.ui.components.IndxffCard
import com.indxff.core.ui.theme.IndxffColors
import com.indxff.user.vm.CommunityAndStoreUiState

@Composable
fun ThemeStoreScreen(
    activeThemeId: String,
    uiState: CommunityAndStoreUiState,
    onApplyTheme: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var previewPreset by remember { mutableStateOf<ThemePreset?>(null) }

    val list = if (tab == 0) ThemeCatalog.colorThemes else ThemeCatalog.gfxThemes

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Color Themes (${ThemeCatalog.colorThemes.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("GFX Animated (${ThemeCatalog.gfxThemes.size})") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(list, key = { it.id }) { preset ->
                val price = uiState.themePrices[preset.id] ?: preset.pricePoints
                val isApplied = activeThemeId == preset.id
                IndxffCard(accentBorder = isApplied) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { previewPreset = preset },
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(parseHexColor(preset.gradientStartHex), parseHexColor(preset.gradientEndHex)),
                                    ),
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(preset.bgHex))
                                    .align(Alignment.BottomEnd),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.name, fontWeight = FontWeight.Bold)
                            Text(
                                text = buildString {
                                    append(if (preset.isAnimatedGfx) "Animated GFX • " else if (preset.isDark) "Dark • " else "Light • ")
                                    append(if (price <= 0.0) "Free" else "${price.toLong()} pts")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = IndxffColors.MetallicGold,
                            )
                        }
                        if (isApplied) {
                            OutlinedButton(onClick = { onApplyTheme("ocean") }) { Text("Reset") }
                        } else {
                            Button(onClick = { onApplyTheme(preset.id) }) { Text("Apply") }
                        }
                    }
                }
            }
        }
    }

    previewPreset?.let { preset ->
        AlertDialog(
            onDismissRequest = { previewPreset = null },
            title = { Text(preset.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, parseHexColor(preset.primaryHex)),
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                    ) {
                        if (preset.isAnimatedGfx) {
                            GfxThemePreviewCanvas(preset = preset, modifier = Modifier.fillMaxSize())
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(parseHexColor(preset.bgHex))
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = "INDxFF Live Preview",
                                    color = parseHexColor(preset.primaryHex),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                        }
                    }
                    Text("Tap Apply to save this theme to your profile.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onApplyTheme(preset.id)
                    previewPreset = null
                }) { Text("Apply Theme") }
            },
            dismissButton = { TextButton(onClick = { previewPreset = null }) { Text("Close") } },
        )
    }
}

@Composable
fun FontStoreScreen(
    activeFontId: String,
    uiState: CommunityAndStoreUiState,
    onApplyFont: (String) -> Unit,
) {
    val allFonts = remember(uiState.customFonts) { ThemeCatalog.builtInFonts + uiState.customFonts }
    var previewName by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            IndxffCard(accentBorder = true) {
                Text("Font Store", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "Active Font: ${activeFontId.ifBlank { "Default" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(allFonts, key = { it.id }) { font ->
            val price = uiState.fontPrices[font.id] ?: font.pricePoints
            val applied = activeFontId == font.id
            IndxffCard(accentBorder = applied) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).clickable { previewName = font.name }) {
                        Text(
                            text = font.name,
                            fontWeight = FontWeight.Bold,
                            fontFamily = if (font.id.contains("orbitron") || font.id.contains("press")) FontFamily.Monospace else FontFamily.Default,
                        )
                        Text(
                            text = (if (font.isCustom) "Custom Admin Font • " else "Built-in • ") +
                                if (price <= 0.0) "Free" else "${price.toLong()} pts",
                            style = MaterialTheme.typography.bodySmall,
                            color = IndxffColors.MetallicGold,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { previewName = font.name }) { Text("Preview") }
                        if (applied) {
                            OutlinedButton(onClick = { onApplyFont("") }) { Text("Remove") }
                        } else {
                            Button(onClick = { onApplyFont(font.id) }) { Text("Apply") }
                        }
                    }
                }
            }
        }
    }

    previewName?.let { name ->
        AlertDialog(
            onDismissRequest = { previewName = null },
            title = { Text(name) },
            text = {
                Text(
                    text = "INDxFF Esports Arena — Booyah Victory 1234",
                    style = MaterialTheme.typography.titleLarge,
                    color = IndxffColors.ElectricBlue,
                )
            },
            confirmButton = { TextButton(onClick = { previewName = null }) { Text("Close") } },
        )
    }
}
