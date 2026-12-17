package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object OnboardingRoute

@Serializable
data object PermissionRoute

@Serializable
data object HomeRoute

@Serializable
data object StatisticsRoute

@Serializable
data class DetailedStatisticsRoute(val initialTabName: String = "APPS")

@Serializable
data object AppUsageRoute

@Serializable
data object ChallengesRoute

@Serializable
data object FocusRoute

@Serializable
data object AchievementsRoute

@Serializable
data object ProfileRoute

@Serializable
data object SettingsRoute

@Serializable
data object AppLimitsRoute

@Serializable
data object MyProgressRoute
