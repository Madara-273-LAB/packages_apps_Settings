/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.display.ambient

import android.content.Context
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.preference.PreferenceViewHolder
import com.android.settingslib.PrimarySwitchPreference
import com.android.settingslib.widget.preference.twotarget.R

/** Always-on display entry which opens its page without showing an arrow. */
class AmbientDisplaySwitchPreference(context: Context) : PrimarySwitchPreference(context) {

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val divider = holder.findViewById(R.id.two_target_divider) as? ViewGroup ?: return
        divider.children.filterIsInstance<ImageView>().forEach { it.isVisible = false }
    }
}
