package com.example.naturequesthomescreen

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.example.naturequesthomescreen.ui.theme.LocalAppearanceSettings
import com.example.naturequesthomescreen.ui.theme.currentAppearanceDarkMode

@Composable
fun HomeMenu(
    onLikedPostsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    iconTint: Color = LocalContentColor.current
) {
    var expanded by remember { mutableStateOf(false) }

    val settings = LocalAppearanceSettings.current
    val darkMode = currentAppearanceDarkMode()

    Box {
        IconButton(onClick = { expanded = !expanded }) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Open menu",
                tint = iconTint
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("My profile") },
                onClick = {
                    expanded = false
                    onProfileClick()
                }
            )

            DropdownMenuItem(
                text = { Text("Dark mode") },
                onClick = {
                    settings.setDarkMode(!darkMode)
                },
                trailingIcon = {
                    // The entire menu item handles the toggle.
                    Switch(
                        checked = darkMode,
                        onCheckedChange = null
                    )
                }
            )

            DropdownMenuItem(
                text = { Text("Liked posts") },
                onClick = {
                    expanded = false
                    onLikedPostsClick()
                }
            )

            DropdownMenuItem(
                text = { Text("Notifications") },
                onClick = {
                    expanded = false
                    onNotificationsClick()
                }
            )
        }
    }
}