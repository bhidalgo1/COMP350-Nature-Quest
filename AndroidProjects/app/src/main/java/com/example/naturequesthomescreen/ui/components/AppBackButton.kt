package com.example.naturequesthomescreen.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.naturequesthomescreen.R
import com.example.naturequesthomescreen.ui.theme.currentAppearanceDarkMode

/** Same size, chevron, color resource and elevation as the map's back button. */
@Composable
fun AppBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String = "Back"
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val dark = currentAppearanceDarkMode()
    val background = remember(context, configuration, dark) {
        val mapConfiguration = Configuration(configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    (if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
        }
        Color(context.createConfigurationContext(mapConfiguration).getColor(R.color.map_back_button))
    }
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp).shadow(6.dp, CircleShape),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = background,
            contentColor = Color.White
        )
    ) {
        Icon(painterResource(R.drawable.ic_back_arrow), contentDescription, Modifier.size(24.dp))
    }
}
