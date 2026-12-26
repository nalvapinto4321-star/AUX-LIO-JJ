package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.InstalledGameInfo
import com.example.data.MainUiState
import com.example.data.OptimizationModuleId
import com.example.ui.components.DotRadioToggle
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberCardActive
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.ElectricYellow
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun ProGamesScreen(
    uiState: MainUiState,
    onSearchChange: (String) -> Unit,
    onToggleOnlyGamesFilter: () -> Unit,
    onRefreshApps: () -> Unit,
    onTogglePinGame: (InstalledGameInfo) -> Unit,
    onLaunchGamePro: (InstalledGameInfo) -> Unit,
    onOpenAppSettings: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pinnedGames = remember(uiState.installedApps, uiState.pinnedGamePackages) {
        uiState.installedApps.filter { it.packageName in uiState.pinnedGamePackages }
    }

    val filteredCatalog = remember(
        uiState.installedApps,
        uiState.searchQuery,
        uiState.onlyGamesFilter
    ) {
        val q = uiState.searchQuery.trim().lowercase()
        uiState.installedApps.filter { app ->
            val matchesFilter = !uiState.onlyGamesFilter || app.isDetectedGame
            val matchesQuery = q.isEmpty() ||
                app.appName.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section Header
        item(key = "pro_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OTIMIZAÇÃO PRO",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ElectricYellow
                    )
                    Text(
                        text = "Escolha jogos instalados no celular para modo leve e fluido",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                IconButton(
                    onClick = onRefreshApps,
                    modifier = Modifier.testTag("refresh_games_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Atualizar lista de jogos",
                        tint = NeonAmber
                    )
                }
            }
        }

        // Pinned PRO Games Deck
        if (pinnedGames.isEmpty()) {
            item(key = "empty_pinned") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp),
                    color = CyberCard,
                    border = BorderStroke(1.dp, CyberOrange.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = CyberOrange,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Nenhum jogo na Otimização PRO",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ative a bolinha ao lado de qualquer jogo instalado abaixo para liberar RAM, reduzir lag e abrir com desempenho otimizado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            item(key = "pinned_label") {
                Text(
                    text = "// SEUS JOGOS NO MODO PRO (${pinnedGames.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = ElectricYellow
                )
            }

            items(items = pinnedGames, key = { "pinned_${it.packageName}" }) { game ->
                PinnedProGameCard(
                    game = game,
                    activeTags = OptimizationModuleId.entries
                        .filter { uiState.enabledModules[it] == true }
                        .map { it.badgeTag }
                        .take(3),
                    onLaunch = { onLaunchGamePro(game) },
                    onUnpin = { onTogglePinGame(game) },
                    onOpenSettings = { onOpenAppSettings(game.packageName) }
                )
            }
        }

        // Catalog Search & Filter
        item(key = "catalog_controls") {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "// ESCOLHER JOGO INSTALADO",
                style = MaterialTheme.typography.titleSmall,
                color = NeonAmber
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = {
                    Text("Buscar jogo ou app instalado...", color = TextMuted)
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = NeonAmber
                    )
                },
                singleLine = true,
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricYellow,
                    unfocusedBorderColor = CyberCardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = CyberCard,
                    unfocusedContainerColor = CyberCard,
                    cursorColor = ElectricYellow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("games_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChipCyber(
                    label = "TODOS (${uiState.installedApps.size})",
                    selected = !uiState.onlyGamesFilter,
                    onClick = { if (uiState.onlyGamesFilter) onToggleOnlyGamesFilter() },
                    testTag = "filter_all_apps"
                )
                val gamesCount = uiState.installedApps.count { it.isDetectedGame }
                FilterChipCyber(
                    label = "SÓ JOGOS ($gamesCount)",
                    selected = uiState.onlyGamesFilter,
                    onClick = { if (!uiState.onlyGamesFilter) onToggleOnlyGamesFilter() },
                    testTag = "filter_only_games"
                )
            }
        }

        if (uiState.isLoadingApps) {
            item(key = "loading_apps") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ElectricYellow)
                }
            }
        } else if (filteredCatalog.isEmpty()) {
            item(key = "empty_filter") {
                Text(
                    text = "Nenhum app encontrado para o filtro atual.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            }
        } else {
            items(items = filteredCatalog, key = { "cat_${it.packageName}" }) { app ->
                val isPinned = app.packageName in uiState.pinnedGamePackages
                CatalogAppRow(
                    app = app,
                    isPinned = isPinned,
                    onTogglePin = { onTogglePinGame(app) },
                    onQuickLaunch = { onLaunchGamePro(app) }
                )
            }
        }
    }
}

@Composable
private fun PinnedProGameCard(
    game: InstalledGameInfo,
    activeTags: List<String>,
    onLaunch: () -> Unit,
    onUnpin: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pinned_game_${game.packageName}"),
        shape = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp),
        color = CyberCardActive,
        border = BorderStroke(
            1.4.dp,
            Brush.linearGradient(listOf(CyberOrange, ElectricYellow))
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconBitmap(drawable = game.icon, name = game.appName, size = 50.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = game.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = ElectricYellow,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "PRO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = VoidBlack,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = if (activeTags.isEmpty()) "Perfil base leve ativo" else activeTags.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonAmber,
                        maxLines = 1
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Configurações do app ${game.appName}",
                        tint = TextSecondary
                    )
                }
                DotRadioToggle(
                    checked = true,
                    onCheckedChange = onUnpin,
                    contentDescriptionText = "Remover ${game.appName} do Modo PRO",
                    testTag = "unpin_dot_${game.packageName}"
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onLaunch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("launch_pro_${game.packageName}"),
                shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberOrange,
                    contentColor = VoidBlack
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "OTIMIZAR E JOGAR",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun CatalogAppRow(
    app: InstalledGameInfo,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onQuickLaunch: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
            .clickable(onClick = onTogglePin),
        shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
        color = if (isPinned) CyberCardActive else CyberCard,
        border = BorderStroke(1.dp, if (isPinned) CyberOrange else CyberCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconBitmap(drawable = app.icon, name = app.appName, size = 42.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isPinned) ElectricYellow else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isDetectedGame) {
                        Surface(
                            color = CyberOrange.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "JOGO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ElectricYellow,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onQuickLaunch) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Abrir ${app.appName}",
                    tint = NeonAmber
                )
            }

            DotRadioToggle(
                checked = isPinned,
                onCheckedChange = onTogglePin,
                contentDescriptionText = "${app.appName} no Modo PRO",
                testTag = "pin_dot_${app.packageName}"
            )
        }
    }
}

@Composable
private fun FilterChipCyber(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .testTag(testTag)
            .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
            .clickable(onClick = onClick),
        shape = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
        color = if (selected) CyberOrange else CyberCard,
        border = BorderStroke(1.dp, if (selected) ElectricYellow else CyberCardBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
                color = if (selected) VoidBlack else TextSecondary
            )
        }
    }
}

@Composable
private fun AppIconBitmap(
    drawable: Drawable?,
    name: String,
    size: androidx.compose.ui.unit.Dp
) {
    val bitmap = remember(drawable) {
        drawable?.let { d ->
            runCatching {
                val bmp = Bitmap.createBitmap(
                    d.intrinsicWidth.coerceAtLeast(64),
                    d.intrinsicHeight.coerceAtLeast(64),
                    Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(bmp)
                d.setBounds(0, 0, canvas.width, canvas.height)
                d.draw(canvas)
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = name,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF2B1C0E)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = name,
                tint = NeonAmber
            )
        }
    }
}
