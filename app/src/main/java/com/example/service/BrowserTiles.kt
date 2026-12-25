package com.example.service

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.core.RouterConnector
import com.example.core.SecureVault
import com.example.engine.WebProxyEnforcer

/**
 * Quick Settings Tile 1: Instant App-Wide Emergency Kill Switch.
 */
class KillSwitchTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            label = "I2P Kill Switch"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        RouterConnector.killAllConnections()
        SecureVault.rotateAndWipeMemoryKeys()
        WebProxyEnforcer.resetSignatureForKillSwitch()
        KillSwitchController.triggerKillSwitch()
        KillSwitchService.stop(this)
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "Session Wiped"
            updateTile()
        }
    }
}

/**
 * Quick Settings Tile 2: Open a fresh Private .i2p tab immediately.
 */
class QuickPrivateTabTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "Private .i2p Tab"
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_OPEN_PRIVATE_TAB
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pending = android.app.PendingIntent.getActivity(
                this,
                402,
                intent,
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
            )
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        const val ACTION_OPEN_PRIVATE_TAB = "com.aistudio.i2pbrowser.ACTION_PRIVATE_TAB"
    }
}
