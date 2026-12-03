/*
 * SPDX-FileCopyrightText: 2026 kenway214
 * SPDX-FileCopyrightText: Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.fuelgauge.powerinsight

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment

/**
 * Trampoline fragment preserving compatibility with callers (such as PowerInsightService
 * notifications) that launch PowerInsight via SubSettings + EXTRA_SHOW_FRAGMENT.
 */
class PowerInsightSettings : Fragment() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            val activity = requireActivity()
            activity.startActivity(Intent(activity, PowerInsightActivity::class.java))
            activity.finish()
        }
    }
}
