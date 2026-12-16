/* Copyright 2026 SandFly contributors. Licensed under the Apache License, Version 2.0. */
package io.github.aaron_gh.sandfly.screenreader.selector

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.core.content.edit
import androidx.preference.Preference
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceViewHolder
import androidx.preference.TwoStatePreference
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuiteSwitchPreference
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.preference.ItemOrder
import io.github.aaron_gh.sandfly.screenreader.preference.base.ItemListFragment
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment
import io.github.aaron_gh.sandfly.screenreader.preference.base.focusAfterLayout
import io.github.aaron_gh.sandfly.screenreader.preference.base.positionText
import io.github.aaron_gh.sandfly.screenreader.preference.base.setMoveActions
import io.github.aaron_gh.sandfly.utils.SharedPreferencesUtils

/**
 * One of the two reading control lists: every control the list can hold, in its order, each with a
 * switch that says whether it is in the list. Move up, Move down, Move to top, Move to bottom and
 * Move before, as accessibility actions on the row, reorder it, and Restore default order puts the
 * controls back in their default order.
 */
abstract class ReadingControlScreen : SandFlyBaseFragment(R.xml.selector_menu_preferences) {

  /** Whether this screen shows the web list rather than the standard one. */
  protected abstract val web: Boolean

  private lateinit var prefs: SharedPreferences
  private val controls = LinkedHashMap<String, CharSequence>()
  // The settings of the screen that are options of controls, each with the keys of its controls.
  private val options = LinkedHashMap<Preference, List<String>>()
  private val orderKeys = ArrayList<String>()

  /** The setting that keeps the order of this list. */
  private val orderKey: String
    get() = if (web) ItemOrder.READING_CONTROLS_WEB_KEY else ItemOrder.READING_CONTROLS_KEY

  override fun getTitle(): CharSequence =
    getString(
      if (web) R.string.reading_controls_web_screen else R.string.reading_controls_standard_screen
    )

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    super.onCreatePreferences(savedInstanceState, rootKey)
    prefs = SharedPreferencesUtils.getSharedPreferences(requireContext())
    readControls()
    build()
  }

  /** Reads the controls of this list, with their titles, from the reading controls XML screen. */
  private fun readControls() {
    val screen = preferenceScreen ?: return
    fun walk(group: PreferenceGroup) {
      for (i in 0 until group.preferenceCount) {
        val preference = group.getPreference(i)
        if (preference is PreferenceGroup) {
          walk(preference)
        } else if (preference is TwoStatePreference) {
          val key = preference.key ?: continue
          val setting = settingFor(requireContext(), key) ?: continue
          val inList =
            if (web) SelectorController.inWebList(setting)
            else SelectorController.inStandardList(setting)
          if (inList) {
            controls[key] = preference.title ?: key
          }
        } else {
          val optionItems = ItemListFragment.optionItems(preference)
          if (optionItems != null) {
            options[preference] = optionItems
          }
        }
      }
    }
    walk(screen)
  }

  private fun build() {
    val context = requireContext()
    val screen = preferenceManager.createPreferenceScreen(context)
    preferenceScreen = screen
    screen.addPreference(
      Preference(context).apply {
        key = "${orderKey}_restore_default_order"
        title = getString(R.string.reading_controls_restore_default_order)
        isPersistent = false
        isIconSpaceReserved = false
        setOnPreferenceClickListener {
          prefs.edit { remove(orderKey) }
          build()
          true
        }
      }
    )
    orderKeys.clear()
    orderKeys.addAll(savedOrder())
    // An option is one of the switches read from the XML screen, so it still belongs to that screen,
    // and to the screen this built last. It is taken out of whichever holds it before it is added
    // here, and added once, after the first of its controls that is in the list.
    val placed = HashSet<Preference>()
    orderKeys.forEachIndexed { index, key ->
      screen.addPreference(Row(context, key, index).apply { order = index * OPTION_STEP })
      if (web) return@forEachIndexed
      val option = optionOf(key) ?: return@forEachIndexed
      if (!placed.add(option)) return@forEachIndexed
      option.order = index * OPTION_STEP + 1
      option.parent?.removePreference(option)
      screen.addPreference(option)
      showOptionIfItsControlIsOn(option)
    }
  }

  /** The switch that is an option of the control [key], or null. */
  private fun optionOf(key: String): Preference? =
    options.entries.firstOrNull { key in it.value }?.key

  /** Shows the option only while one of its controls is in the list and on. */
  private fun showOptionIfItsControlIsOn(option: Preference) {
    option.isVisible = (options[option] ?: emptyList()).any { it in orderKeys && isOn(it) }
  }

  /**
   * The order of the list: the one saved for it, or, the first time, his saved standard order kept
   * for the controls this list has. A control the order never named goes at the end.
   */
  private fun savedOrder(): List<String> {
    val defaults = controls.keys.toList()
    val saved = prefs.getString(orderKey, null)
    if (saved != null) {
      return ItemOrder.ordered(prefs, orderKey, defaults)
    }
    val standard = ItemOrder.ordered(prefs, ItemOrder.READING_CONTROLS_KEY, defaults)
    val seeded = standard.filter { it in controls } + defaults.filter { it !in standard }
    ItemOrder.save(prefs, orderKey, seeded)
    return seeded
  }

  private fun saveOrder() {
    ItemOrder.save(prefs, orderKey, orderKeys)
  }

  /** The key of the switch of a control on this screen. */
  private fun switchKey(key: String): String {
    val setting = settingFor(requireContext(), key)
    return if (web && setting != null && SelectorController.inBothLists(setting)) {
      SelectorController.webSwitchKey(key)
    } else {
      key
    }
  }

  /** Whether the control is in the list. */
  private fun isOn(key: String): Boolean {
    val setting = settingFor(requireContext(), key)
    return if (setting == null) {
      prefs.getBoolean(key, true)
    } else {
      SelectorController.switchOn(requireContext(), prefs, setting, web)
    }
  }

  private fun move(key: String, offset: Int): Boolean {
    val from = orderKeys.indexOf(key)
    val to = from + offset
    if (from < 0 || to !in orderKeys.indices) {
      return false
    }
    orderKeys.add(to, orderKeys.removeAt(from))
    saveOrder()
    rebuild(key, to)
    return true
  }

  /** Rebuilds the screen, then focuses [key] and says its new position. */
  private fun rebuild(key: String, index: Int) {
    build()
    val row = findPreference<Preference>(switchKey(key))
    val list = listView ?: return
    focusAfterLayout(list, row, positionText(list, index, orderKeys.size))
  }

  /** A control of the list, with its switch and its move actions. */
  private inner class Row(context: Context, private val controlKey: String, index: Int) :
    AccessibilitySuiteSwitchPreference(context) {
    init {
      key = switchKey(controlKey)
      title = controls[controlKey]
      isPersistent = false
      isIconSpaceReserved = false
      order = index
      isChecked = isOn(controlKey)
      setOnPreferenceChangeListener { _, value ->
        prefs.edit { putBoolean(switchKey(controlKey), value as Boolean) }
        // An option goes with its control: it leaves the screen when its control is switched off.
        if (!web) {
          optionOf(controlKey)?.let { showOptionIfItsControlIsOn(it) }
        }
        true
      }
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
      super.onBindViewHolder(holder)
      setMoveActions(
        holder.itemView,
        orderKeys.indexOf(controlKey),
        orderKeys.size,
        { orderKeys.map { controls[it] ?: it } },
      ) {
        move(controlKey, it)
      }
    }
  }

  companion object {
    // Leaves room after each control for its options.
    private const val OPTION_STEP = 100

    /** The setting of the control whose switch has the preference key [key], or null. */
    private fun settingFor(context: Context, key: String): SelectorController.Setting? =
      SelectorController.Setting.values().firstOrNull {
        SelectorController.switchKeyOf(context, it) == key
      }
  }
}

/** Reading controls > Standard view navigation: the standard list, one flat list of switches. */
class StandardReadingControlScreen : ReadingControlScreen() {
  override val web: Boolean
    get() = false
}

/** Reading controls > Web navigation: the web list, one flat list of switches. */
class WebReadingControlScreen : ReadingControlScreen() {
  override val web: Boolean
    get() = true
}
