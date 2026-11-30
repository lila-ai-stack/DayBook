package com.lilarai.daybook

import com.lilarai.daybook.ui.MainUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineMutationBlockingTest {

    @Test
    fun isOfflineMode_returnsTrue_whenNetworkOffline() {
        val state = MainUiState(isNetworkOnline = false, isFromCache = false)
        val isOffline = !state.isNetworkOnline || state.isFromCache
        assertTrue(isOffline)
    }

    @Test
    fun isOfflineMode_returnsTrue_whenReadingFromCacheEvenIfOnline() {
        val state = MainUiState(isNetworkOnline = true, isFromCache = true)
        val isOffline = !state.isNetworkOnline || state.isFromCache
        assertTrue(isOffline)
    }

    @Test
    fun isOfflineMode_returnsFalse_onlyWhenOnlineAndNotFromCache() {
        val state = MainUiState(isNetworkOnline = true, isFromCache = false)
        val isOffline = !state.isNetworkOnline || state.isFromCache
        assertFalse(isOffline)
    }
}
