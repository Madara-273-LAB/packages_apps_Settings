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

package com.android.settings.homepage

import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.NestedScrollView
import androidx.preference.Preference
import androidx.preference.PreferenceGroupAdapter
import androidx.preference.PreferenceViewHolder
import androidx.preference.R as PreferenceR
import androidx.recyclerview.widget.RecyclerView
import com.android.settings.R
import com.android.settings.widget.HighlightableTopLevelPreferenceAdapter
import com.android.settingslib.widget.SettingsThemeHelper
import com.android.settingslib.widget.theme.R as ThemeR
import kotlin.math.roundToInt

/** Lays out the homepage rows in Compose using the themed Preference views and their binders. */
internal class HomepagePreferenceList(
    private val activity: SettingsHomepageActivity,
    private val preferenceList: RecyclerView,
) {
    private var adapter by mutableStateOf<PreferenceGroupAdapter?>(null)
    private var revision by mutableIntStateOf(0)
    private var horizontalPaddingPx by mutableIntStateOf(preferenceList.paddingLeft)
    private var displayedRows = emptyList<PreferenceRow>()
    private val scrollView =
        activity.requireViewById<NestedScrollView>(R.id.main_content_scrollable_container)

    private val observer = object : RecyclerView.AdapterDataObserver() {
        override fun onChanged() { revision++ }
        override fun onItemRangeChanged(positionStart: Int, itemCount: Int) = onChanged()
        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) = onChanged()
        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) = onChanged()
        override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) =
            onChanged()
    }

    private val layoutListener = ViewTreeObserver.OnGlobalLayoutListener {
        displayedRows.any { activity.alignSearchBarWithRow(it.holder.itemView) }
        (adapter as? HighlightableTopLevelPreferenceAdapter)?.requestHighlight()
    }

    private val attachListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) {
            view.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
        }

        override fun onViewDetachedFromWindow(view: View) {
            view.viewTreeObserver.removeOnGlobalLayoutListener(layoutListener)
        }
    }

    private val composeView = ComposeView(preferenceList.context).apply {
        addOnAttachStateChangeListener(attachListener)
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            adapter?.let { current ->
                key(current) { Preferences(current) }
            }
        }
    }

    init {
        // PreferenceFragmentCompat still binds the preference hierarchy and its callbacks.
        preferenceList.visibility = View.GONE
        val parent = preferenceList.parent as ViewGroup
        parent.addView(
            composeView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    fun bind(newAdapter: PreferenceGroupAdapter?) {
        if (adapter == newAdapter) return
        adapter?.unregisterAdapterDataObserver(observer)
        (adapter as? HighlightableTopLevelPreferenceAdapter)?.setHomepageScrollTarget(null)
        displayedRows = emptyList()
        adapter = newAdapter
        newAdapter?.registerAdapterDataObserver(observer)
        (newAdapter as? HighlightableTopLevelPreferenceAdapter)
            ?.setHomepageScrollTarget(::scrollToPosition)
    }

    fun setHorizontalPadding(padding: Int) {
        horizontalPaddingPx = padding
    }

    fun close() {
        bind(null)
        if (composeView.isAttachedToWindow) attachListener.onViewDetachedFromWindow(composeView)
        composeView.removeOnAttachStateChangeListener(attachListener)
    }

    @Composable
    private fun Preferences(current: PreferenceGroupAdapter) {
        val rowSpacing = remember { RowSpacing(preferenceList) }
        val padding = with(LocalDensity.current) { horizontalPaddingPx.toDp() }
        // Keep each view with its preference across insertion and removal of dynamic tiles.
        val generation = revision
        val rows = List(current.itemCount) { position ->
            val preference = current.getItem(position)
            val viewType = current.getItemViewType(position)
            key(preference, viewType) {
                remember { PreferenceRow(current.onCreateViewHolder(preferenceList, viewType)) }
            }
        }
        SideEffect { displayedRows = rows }

        // The existing NestedScrollView scrolls the suggestions, cards and rows together.
        Column(Modifier.fillMaxWidth()) {
            rows.forEachIndexed { position, row ->
                val preference = current.getItem(position)
                key(row) {
                    val margins = row.holder.itemView.layoutParams as? ViewGroup.MarginLayoutParams
                    val top = with(LocalDensity.current) { (margins?.topMargin ?: 0).toDp() }
                    val bottom = with(LocalDensity.current) { (margins?.bottomMargin ?: 0).toDp() }
                    AndroidView(
                        factory = { row.holder.itemView },
                        modifier = Modifier.fillMaxWidth()
                            .padding(start = padding, top = top, end = padding, bottom = bottom),
                        update = {
                            row.bind(current, preference, position, generation)
                        },
                    )
                    val next = rows.getOrNull(position + 1)
                    if (rowSpacing.expressive ||
                        (row.dividerBelow && (next?.dividerAbove ?: rowSpacing.afterLast))
                    ) {
                        rowSpacing.Gap()
                    }
                }
            }
        }
    }

    private fun scrollToPosition(position: Int): Boolean {
        val row = displayedRows.getOrNull(position)?.holder?.itemView ?: return false
        if (!row.isLaidOut || !row.isAttachedToWindow || !scrollView.isShown) return false

        scrollView.scrollTo(0, 0)
        val bounds = Rect(0, 0, row.width, row.height)
        scrollView.offsetDescendantRectToMyCoords(row, bounds)
        if (bounds.bottom > scrollView.height - scrollView.paddingBottom) {
            scrollView.scrollTo(0, bounds.top - scrollView.paddingTop)
        }
        return true
    }

    private class PreferenceRow(val holder: PreferenceViewHolder) {
        var dividerAbove by mutableStateOf(false)
            private set
        var dividerBelow by mutableStateOf(false)
            private set
        private var boundGeneration = -1
        private var boundPosition = RecyclerView.NO_POSITION

        fun bind(
            adapter: PreferenceGroupAdapter,
            preference: Preference?,
            position: Int,
            generation: Int,
        ) {
            if (boundGeneration == generation && boundPosition == position) return
            if (adapter.getItem(position) !== preference) return
            adapter.onBindViewHolder(holder, position)
            boundGeneration = generation
            boundPosition = position
            dividerAbove = holder.isDividerAllowedAbove
            dividerBelow = holder.isDividerAllowedBelow
        }
    }

    private class RowSpacing(view: View) {
        val expressive = SettingsThemeHelper.isExpressiveTheme(view.context)
        val afterLast: Boolean
        private val height: Int
        private val divider: Drawable?

        init {
            val attrs = view.context.obtainStyledAttributes(
                null,
                PreferenceR.styleable.PreferenceFragmentCompat,
                PreferenceR.attr.preferenceFragmentCompatStyle,
                0,
            )
            try {
                afterLast = attrs.getBoolean(
                    PreferenceR.styleable.PreferenceFragmentCompat_allowDividerAfterLastItem, true
                )
                divider = if (expressive) null else attrs.getDrawable(
                    PreferenceR.styleable.PreferenceFragmentCompat_android_divider
                )
                height = if (expressive) {
                    view.resources.getDimensionPixelSize(
                        ThemeR.dimen.settingslib_expressive_space_extrasmall1
                    )
                } else {
                    attrs.getDimensionPixelSize(
                        PreferenceR.styleable.PreferenceFragmentCompat_android_dividerHeight,
                        divider?.intrinsicHeight ?: 0,
                    ).coerceAtLeast(0)
                }
            } finally {
                attrs.recycle()
            }
        }

        @Composable
        fun Gap() {
            if (height == 0) return
            val gap = with(LocalDensity.current) { height.toDp() }
            Spacer(
                Modifier.fillMaxWidth().height(gap).drawBehind {
                    divider?.let {
                        it.setBounds(0, 0, size.width.roundToInt(), size.height.roundToInt())
                        it.draw(drawContext.canvas.nativeCanvas)
                    }
                }
            )
        }
    }
}
