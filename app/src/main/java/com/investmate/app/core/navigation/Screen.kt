package com.investmate.app.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val titleResId: Int, val icon: ImageVector) {
    object Home : Screen("home", com.investmate.app.R.string.nav_home, Icons.Default.Home)
    object Goals : Screen("goals", com.investmate.app.R.string.nav_goals, Icons.Default.Star)
    object Investments : Screen("investments", com.investmate.app.R.string.nav_investments, Icons.AutoMirrored.Filled.List)
    object News : Screen("news", com.investmate.app.R.string.nav_news, Icons.Default.PlayArrow)
    object Calculators : Screen("calculators", com.investmate.app.R.string.nav_calculators, Icons.Default.Info)
}