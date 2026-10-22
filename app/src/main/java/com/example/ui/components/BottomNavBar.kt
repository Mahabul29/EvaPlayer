package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import com.example.ui.theme.ThemeState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DividerDark
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.MainTab

data class NavTabItem(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun EvaBottomNavBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavTabItem(MainTab.FOLDERS, stringResource(R.string.tab_folders), Icons.Filled.Folder, Icons.Outlined.Folder),
        NavTabItem(MainTab.VIDEOS, stringResource(R.string.tab_videos), Icons.Filled.Image, Icons.Outlined.Image),
        NavTabItem(MainTab.FILE_SHARE, stringResource(R.string.tab_file_share), Icons.Filled.Share, Icons.Outlined.Share),
        NavTabItem(MainTab.SETTINGS, stringResource(R.string.tab_settings), Icons.Filled.Settings, Icons.Outlined.Settings)
    )

    val light = ThemeState.isLight
    // Glass palette (frosted tint, rim light, selected capsule)
    val glassTop = if (light) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.14f)
    val glassBottom = if (light) Color.White.copy(alpha = 0.58f) else Color.White.copy(alpha = 0.05f)
    val rimTop = if (light) Color.White else Color.White.copy(alpha = 0.38f)
    val rimBottom = if (light) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.06f)
    val selectedGlass = if (light) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f)
    val pillShape = RoundedCornerShape(36.dp)

    // Floating pill: the outer Box only provides spacing around it
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = pillShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(pillShape)
                .background(Color(0xFF1C1C1E).copy(alpha = if (light) 0.0f else 0.72f))
                .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
                    shape = pillShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = selectedTab == item.tab
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(30.dp))
                        .background(if (isSelected) selectedGlass else Color.Transparent)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) { onTabSelected(item.tab) }
                        .padding(vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = if (isSelected) GreenAccent else TextSecondary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = item.label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) TextPrimary else TextSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }
    }
}
