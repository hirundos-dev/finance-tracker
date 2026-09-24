package com.example.financetrackercompose.ui.components

import com.example.financetrackercompose.navigation.Screen

fun tabIndexForRoute(currentRoute: String?, screens: List<Screen>): Int {
    if (currentRoute == null) return -1
    return screens.indexOfFirst { it.route == currentRoute }
}