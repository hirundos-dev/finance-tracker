package com.example.financetrackercompose.ui.components

object FaceDownDetector {
    const val HIDE_THRESHOLD_Z = -8f
    const val SHOW_THRESHOLD_Z = -6f

    fun nextHidden(z: Float, currentlyHidden: Boolean): Boolean =
        if (currentlyHidden) z < SHOW_THRESHOLD_Z else z < HIDE_THRESHOLD_Z
}

class FaceDownToggleGate {
    private var lastHidden = false
    private var initialized = false

    /** @return true при новом переходе «экран вниз» (rising edge) — не более одного на переворот. */
    fun onGravity(z: Float): Boolean {
        val hidden = FaceDownDetector.nextHidden(z, lastHidden)
        if (!initialized) {
            lastHidden = hidden
            initialized = true
            return false
        }
        val risingEdge = !lastHidden && hidden
        lastHidden = hidden
        return risingEdge
    }

    fun reset() {
        lastHidden = false
        initialized = false
    }
}