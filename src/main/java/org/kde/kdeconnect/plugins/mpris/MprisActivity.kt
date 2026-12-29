/*
 * SPDX-FileCopyrightText: 2014 Albert Vaca Cintora <albertvaka@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */
package org.kde.kdeconnect.plugins.mpris

import com.google.android.material.appbar.AppBarLayout
import androidx.viewpager2.widget.ViewPager2
import androidx.core.view.updateLayoutParams
import androidx.core.view.isVisible
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.activity.OnBackPressedCallback
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import org.kde.kdeconnect.KdeConnect
import org.kde.kdeconnect.base.BaseActivity
import org.kde.kdeconnect.extensions.viewBinding
import org.kde.kdeconnect.plugins.systemvolume.SystemVolumeFragment
import org.kde.kdeconnect.ui.PluginSettingsActivity
import org.kde.kdeconnect.ui.compose.components.addDeviceDisconnectedOverlay
import org.kde.kdeconnect_tp.R
import org.kde.kdeconnect_tp.databinding.ActivityMprisBinding

class MprisActivity : BaseActivity<ActivityMprisBinding>() {

    override val binding: ActivityMprisBinding by viewBinding(ActivityMprisBinding::inflate)

    private lateinit var mprisPagerAdapter: MprisPagerAdapter
    private lateinit var plugin: MprisPlugin

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN -> {
                val pagePosition = binding.mprisPager.currentItem
                if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                    mprisPagerAdapter.onVolumeUp(pagePosition)
                } else {
                    mprisPagerAdapter.onVolumeDown(pagePosition)
                }
                true
            }

            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN -> true
            else -> super.onKeyUp(keyCode, event)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        plugin = KdeConnect.getInstance().getDevicePlugin<MprisPlugin>(intent.getStringExtra(EXTRA_DEVICE_ID))
            ?: return finish()
        binding.root.addDeviceDisconnectedOverlay(plugin.device)

        mprisPagerAdapter = MprisPagerAdapter(this, plugin.device.deviceId)
        binding.mprisPager.adapter = mprisPagerAdapter

        binding.mprisPager.isUserInputEnabled = false // Swiping is for the position and volume of the player
        onBackPressedDispatcher.addCallback(this, backToPlayer)
        binding.mprisPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = onPageChanged(position)
        })
        onPageChanged(binding.mprisPager.currentItem)

        setSupportActionBar(binding.toolbar)
        supportActionBar!!.setDisplayHomeAsUpEnabled(true)
    }

    private val backToPlayer = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            binding.mprisPager.currentItem = PAGE_PLAYER
        }
    }

    fun showSoundOutputs() {
        binding.mprisPager.currentItem = PAGE_SOUND_OUTPUTS
    }

    /** The player draws its own buttons over the cover art, so it doesn't have a toolbar. */
    private fun onPageChanged(position: Int) {
        val isPlayer = position == PAGE_PLAYER
        backToPlayer.isEnabled = !isPlayer
        binding.appBar.isVisible = !isPlayer
        binding.mprisPager.updateLayoutParams<CoordinatorLayout.LayoutParams> {
            behavior = if (isPlayer) null else AppBarLayout.ScrollingViewBehavior()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menu.add(0, MENU_OPEN_SETTINGS, Menu.NONE, R.string.device_menu_plugins)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return if (item.itemId == MENU_OPEN_SETTINGS) {
            startActivity(PluginSettingsActivity.createIntent(this, plugin.device.deviceId, MprisPlugin::class.java.simpleName))
            true
        } else {
            super.onOptionsItemSelected(item)
        }
    }

    internal class MprisPagerAdapter(fragmentActivity: FragmentActivity, private val deviceId: String) :
        ExtendedFragmentAdapter(fragmentActivity) {
        override fun createFragment(position: Int): Fragment = if (position == PAGE_SOUND_OUTPUTS) {
            SystemVolumeFragment.newInstance(deviceId)
        } else {
            MprisNowPlayingFragment.newInstance(deviceId)
        }

        override fun getItemCount(): Int = 2

        fun onVolumeUp(page: Int) {
            val requestedFragment = getFragment(page) ?: return

            if (requestedFragment is VolumeKeyListener) {
                requestedFragment.onVolumeUp()
            }
        }

        fun onVolumeDown(page: Int) {
            val requestedFragment = getFragment(page) ?: return

            if (requestedFragment is VolumeKeyListener) {
                requestedFragment.onVolumeDown()
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        super.onBackPressedDispatcher.onBackPressed()
        return true
    }

    companion object {
        const val EXTRA_DEVICE_ID: String = "deviceId"
        const val EXTRA_PLAYER: String = "player"
        const val MENU_OPEN_SETTINGS: Int = Menu.FIRST
        private const val PAGE_PLAYER = 0
        private const val PAGE_SOUND_OUTPUTS = 1
    }
}
