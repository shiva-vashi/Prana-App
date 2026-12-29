@file:OptIn(ExperimentalMaterial3Api::class)

package com.shivavashi.prana.feature.counter.common

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** Stable tags for UI tests. */
object TestTags {
    const val LIST = "counts_list"
    const val NEW_COUNT = "counts_new"
    const val SORT = "counts_sort"
    const val SETTINGS = "counter_settings"
    const val MORE = "counts_more"
    const val ROW_MENU = "count_row_menu"
    const val TITLE_FIELD = "field_title"
    const val GOAL_FIELD = "field_goal"
    const val DONE_FIELD = "field_done"
    const val GOAL_REQUIRED = "goal_required"
    const val SOUND_SWITCH = "switch_sound"
    const val HAPTICS_SWITCH = "switch_haptics"
    const val KEEP_SCREEN_ON_SWITCH = "switch_keep_screen_on"
    const val EYES_CLOSED_SWITCH = "switch_eyes_closed"
    const val CONFIRM = "dialog_confirm"
    const val COUNT = "counter_count"
    const val COUNTER_TITLE = "counter_title"
    const val MALAS = "counter_malas"
    const val BIG_BUTTON = "counter_big_button"
    const val GROUP_IMPORT = "group_import"
    const val GROUP_IMPORT_MESSAGE = "group_import_message"
    const val INSIGHTS = "group_insights"
    const val ALL_INSIGHTS = "counts_insights"
    const val OPEN_DELETED = "insights_deleted"
    const val DELETED_LIST = "deleted_list"
    const val RESTORE_COUNT = "deleted_restore"
    const val LOCKED = "counter_locked"
    const val SMALL_BUTTON = "counter_small_button"
    const val PLUS = "counter_plus"
    const val MINUS = "counter_minus"
    const val SET_GOAL = "counter_set_goal"
    const val BACK = "counter_back"
    const val GROUP_NAME = "field_group_name"
    const val GROUP_TARGET = "field_group_target"
    const val GROUP_HEADER = "group_header"
    const val GROUP_MENU = "group_menu"
    const val NEW_GROUP = "counts_new_group"
    const val NEW_GROUP_FROM_COUNT = "count_new_group"
    const val DELETE_WITH_COUNTS = "group_delete_counts"
    const val COMPLETED = "groups_completed"
    const val ACTIVE_TOGGLE = "list_active_toggle"
    const val GROUP_NEW_COUNT = "group_new_count"
    const val OPEN_GROUPS = "count_open_groups"
    const val EYES_CLOSED_OPEN = "counter_eyes_closed_open"
    const val EYES_CLOSED = "counter_eyes_closed"
    const val EYES_CLOSED_HINT = "counter_eyes_closed_hint"
}
