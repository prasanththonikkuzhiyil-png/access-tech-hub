/*
 * Copyright 2026 SandFly contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */

package io.github.aaron_gh.sandfly.screenreader.commands

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import androidx.preference.PreferenceViewHolder
import io.github.aaron_gh.sandfly.material.preference.AccessibilitySuitePreferenceCategory
import io.github.aaron_gh.sandfly.screenreader.R
import io.github.aaron_gh.sandfly.screenreader.SandFlyService
import io.github.aaron_gh.sandfly.screenreader.commands.CommandMenus.Place
import io.github.aaron_gh.sandfly.screenreader.documentvision.VisionCommands
import io.github.aaron_gh.sandfly.screenreader.gesture.AppShortcutActions
import io.github.aaron_gh.sandfly.screenreader.notifications.NotificationCodeFragment
import io.github.aaron_gh.sandfly.screenreader.preference.PreferencesActivityUtils
import io.github.aaron_gh.sandfly.screenreader.preference.base.ItemListFragment
import io.github.aaron_gh.sandfly.screenreader.preference.base.SandFlyBaseFragment
import io.github.aaron_gh.sandfly.screenreader.preference.base.announce
import io.github.aaron_gh.sandfly.screenreader.preference.base.focusAfterLayout
import io.github.aaron_gh.sandfly.screenreader.preference.base.positionText
import io.github.aaron_gh.sandfly.screenreader.preference.base.moveOptions
import io.github.aaron_gh.sandfly.screenreader.preference.base.setMoveActions
import io.github.aaron_gh.sandfly.screenreader.preference.search.LiveSearch
import io.github.aaron_gh.sandfly.screenreader.preference.search.SettingsSearch
import io.github.aaron_gh.sandfly.screenreader.selector.ReadingControlCommands

/**
 * The SandFly menu, a custom menu or one of their submenus: its commands and submenus in order,
 * each of which can be moved, moved to another menu, renamed or removed.
 */
class CommandMenuFragment :
  NotificationCodeFragment(R.string.title_pref_category_context_menu), SettingsSearch.FoundKey {

  private val place: Place by lazy {
    Place(
      arguments?.getString(ARG_MENU) ?: CommandMenus.SANDFLY_MENU,
      arguments?.getString(ARG_PARENT),
    )
  }

  private val isSandflyTop: Boolean
    get() = place.menuId == CommandMenus.SANDFLY_MENU && place.parent == null

  // The settings of the SandFly menu screen: those of one command, and the rest.
  private val commandOptions = HashMap<String, MutableList<Preference>>()
  private val generalOptions = ArrayList<Preference>()

  override fun onCreate(savedInstanceState: Bundle?) {
    PreferencesActivityUtils.removeEditingKey(requireContext())
    super.onCreate(savedInstanceState)
  }

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    preferenceManager.setStorageDeviceProtected()
    addPreferencesFromResource(R.xml.context_menu_preferences)
    readOptions(preferenceScreen)
    (commandOptions.values.flatten() + generalOptions).forEach { it.parent?.removePreference(it) }
    super.onCreatePreferences(savedInstanceState, rootKey)
  }

  private fun readOptions(group: PreferenceGroup) {
    val context = requireContext()
    for (i in 0 until group.preferenceCount) {
      val preference = group.getPreference(i)
      val items = ItemListFragment.optionItems(preference)
      when {
        preference is PreferenceGroup -> readOptions(preference)
        items != null ->
          items
            .firstNotNullOfOrNull { MenuCommands.valueOfShowKey(context, it) }
            ?.let { commandOptions.getOrPut(it) { ArrayList() } += preference }
        MenuCommands.valueOfShowKey(context, preference.key.orEmpty()) != null -> {}
        preference.key == getString(R.string.pref_radial_menu_key) -> generalOptions += preference
      }
    }
  }

  override fun getTitle(): CharSequence {
    val context = requireContext()
    val parentId = place.parent
    if (parentId != null) {
      return findSubmenu(CommandMenus.items(context, prefs, place.menuId), parentId)?.name.orEmpty()
    }
    return if (place.menuId == CommandMenus.SANDFLY_MENU) {
      getText(R.string.title_pref_category_context_menu)
    } else {
      customMenu()?.name.orEmpty()
    }
  }

  private fun customMenu(): CommandMenus.Menu? = CommandMenus.find(prefs, place.menuId)

  private fun findSubmenu(nodes: List<CommandMenus.Node>, id: String): CommandMenus.Submenu? {
    for (node in nodes) {
      if (node !is CommandMenus.Submenu) continue
      if (node.id == id) return node
      findSubmenu(node.children, id)?.let {
        return it
      }
    }
    return null
  }

  private fun items(): List<CommandMenus.Node> = CommandMenus.children(requireContext(), prefs, place)

  private fun save(children: List<CommandMenus.Node>) {
    CommandMenus.setChildren(requireContext(), prefs, place, children)
  }

  override fun build(screen: PreferenceGroup) {
    val context = requireContext()
    val nodes = items()
    screen.link(getString(R.string.edge_menu_add_command), null, MenuAddCommandFragment::class.java) {
      putString(ARG_MENU, place.menuId)
      putString(ARG_PARENT, place.parent)
    }
    if (!CommandMenus.isControl(place.menuId)) {
      screen.action(getString(R.string.menu_add_submenu)) { addSubmenu() }
      screen.action(getString(R.string.menu_add_vision_folder)) { addVisionFolder() }
    }

    val current = screen.category(R.string.item_list_current)
    val labels =
      Commands.labels(context, nodes.map { (it as? CommandMenus.Command)?.value.orEmpty() })
    // The names that Move before lists, also of commands that aren't listed here.
    val names =
      nodes.mapIndexed { index, node ->
        when (node) {
          is CommandMenus.Submenu -> node.name
          is CommandMenus.Command -> labels[index] ?: node.value
        }
      }
    nodes.forEachIndexed { index, node ->
      val name =
        when (node) {
          is CommandMenus.Submenu -> node.name
          // A command this device or build doesn't have stays saved, and isn't listed.
          is CommandMenus.Command -> labels[index] ?: return@forEachIndexed
        }
      current.addPreference(ItemRow(context, nodes, names, index, node, name))
      if (node is CommandMenus.Command) {
        commandOptions[node.value]?.forEach { option ->
          option.parent?.removePreference(option)
          option.order = Preference.DEFAULT_ORDER
          current.addPreference(option)
        }
      }
    }

    if (isSandflyTop) {
      generalOptions.forEach { option ->
        option.parent?.removePreference(option)
        option.order = Preference.DEFAULT_ORDER
        screen.addPreference(option)
      }
      screen.action(getString(R.string.menu_reset)) { confirmReset() }
    } else if (place.parent == null) {
      screen.link(getString(R.string.menu_assign), null, CommandFragment::class.java) {
        putString(
          CommandFragment.ARG_COMMAND,
          if (CommandMenus.isControl(place.menuId)) ReadingControlCommands.selectionValue(place.menuId)
          else CommandMenus.commandOf(place.menuId),
        )
      }
      screen.action(getString(R.string.menu_rename)) { renameMenu() }
      screen.action(getString(R.string.menu_delete)) { confirmDeleteMenu() }
    }
  }

  private fun rowKey(node: CommandMenus.Node): String =
    when (node) {
      is CommandMenus.Command -> "menu_row_${node.value}"
      is CommandMenus.Submenu -> "menu_row_${node.id}"
    }

  override fun foundKey(key: String): String {
    val value = MenuCommands.valueOfShowKey(requireContext(), key) ?: return key
    val node = CommandMenus.Command(value)
    return if (node in items()) rowKey(node) else key
  }

  private fun askName(title: CharSequence, text: String = "", onName: (String) -> Unit) {
    askText(title, text, hint = getString(R.string.menu_name)) { name, _, _ ->
      val trimmed = name.trim()
      if (trimmed.isEmpty()) {
        ""
      } else {
        onName(trimmed)
        null
      }
    }
  }

  /**
   * Adds the Vision folder: a submenu holding the Vision commands, for whoever wants them together
   * in this menu. Each of them can also be added on its own, like any other command.
   */
  private fun addVisionFolder() {
    val children = VisionCommands.values.map { CommandMenus.Command(it) }
    save(
      items() +
        CommandMenus.Submenu(CommandMenus.newId(), getString(R.string.vision_folder), children)
    )
    rebuild()
  }

  private fun addSubmenu() {
    askName(getString(R.string.menu_add_submenu)) { name ->
      save(items() + CommandMenus.Submenu(CommandMenus.newId(), name, emptyList()))
      rebuild()
    }
  }

  private fun open(submenu: CommandMenus.Submenu) {
    onPreferenceTreeClick(
      Preference(requireContext()).apply {
        fragment = CommandMenuFragment::class.java.name
        extras.putString(ARG_MENU, place.menuId)
        extras.putString(ARG_PARENT, submenu.id)
      }
    )
  }

  private fun showActions(
    nodes: List<CommandMenus.Node>,
    names: List<CharSequence>,
    index: Int,
    node: CommandMenus.Node,
    name: CharSequence,
  ) {
    val actions = ArrayList<Pair<Int, () -> Unit>>()
    if (node is CommandMenus.Submenu) actions += R.string.menu_open to { open(node) }
    actions += moveOptions(requireContext(), index, nodes.size, { names }) { move(nodes, index, it) }
    val destinations = CommandMenus.destinations(requireContext(), prefs, place, node)
    if (destinations.isNotEmpty()) {
      actions += R.string.menu_move_to to { moveTo(index, node, destinations) }
    }
    if (node is CommandMenus.Submenu) {
      actions += R.string.menu_rename to { renameSubmenu(index, node) }
      actions += R.string.menu_delete to { confirmDeleteSubmenu(index, node) }
    } else {
      actions += R.string.quick_settings_remove to { remove(index, name) }
    }
    choose(name, actions.map { getString(it.first) }) { actions[it].second() }
  }

  private fun move(nodes: List<CommandMenus.Node>, index: Int, offset: Int): Boolean {
    val target = index + offset
    if (index !in nodes.indices || target !in nodes.indices) {
      return false
    }
    val moved = nodes.toMutableList()
    val node = moved.removeAt(index)
    moved.add(target, node)
    save(moved)
    rebuild()
    listView?.let {
      focusAfterLayout(it, findPreference(rowKey(node)), positionText(it, target, moved.size))
    }
    return true
  }

  private fun moveTo(
    index: Int,
    node: CommandMenus.Node,
    destinations: List<CommandMenus.Destination> = CommandMenus.destinations(requireContext(), prefs, place, node),
  ) {
    if (destinations.isEmpty()) return
    val context = requireContext()
    choose(getString(R.string.menu_move_to), destinations.map { it.path }) { chosen ->
      val destination = destinations[chosen]
      if (CommandMenus.moveTo(context, prefs, place, index, destination.place)) {
        rebuild()
        listView?.let { announce(it, getString(R.string.menu_moved, destination.path)) }
      }
    }
  }

  private fun remove(index: Int, name: CharSequence): Boolean {
    val nodes = items()
    if (index !in nodes.indices) {
      return false
    }
    save(nodes.filterIndexed { i, _ -> i != index })
    rebuild()
    listView?.let { announce(it, getString(R.string.quick_settings_removed, name)) }
    return true
  }

  private fun renameSubmenu(index: Int, submenu: CommandMenus.Submenu) {
    askName(getString(R.string.menu_rename), submenu.name) { name ->
      save(items().mapIndexed { i, node -> if (i == index) submenu.copy(name = name) else node })
      rebuild()
    }
  }

  private fun confirmDeleteSubmenu(index: Int, submenu: CommandMenus.Submenu) {
    dialog()
      .setMessage(getString(R.string.menu_delete_confirm, submenu.name))
      .setPositiveButton(R.string.menu_delete) { _, _ -> remove(index, submenu.name) }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
  }

  private fun confirmReset() {
    dialog()
      .setMessage(R.string.menu_reset_confirm)
      .setPositiveButton(R.string.menu_reset) { _, _ ->
        CommandMenus.resetSandfly(requireContext(), prefs)
        rebuild()
      }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
  }

  private fun renameMenu() {
    val menu = customMenu() ?: return
    askName(getString(R.string.menu_rename), menu.name) { name ->
      CommandMenus.rename(prefs, menu.id, name)
      activity?.title = name
      rebuild()
    }
  }

  private fun confirmDeleteMenu() {
    val menu = customMenu() ?: return
    dialog()
      .setMessage(getString(R.string.menu_delete_confirm, menu.name))
      .setPositiveButton(R.string.menu_delete) { _, _ ->
        CommandMenus.delete(prefs, menu.id)
        requireActivity().onBackPressedDispatcher.onBackPressed()
      }
      .setNegativeButton(android.R.string.cancel, null)
      .show()
  }

  /** A command or submenu, at [index] of [nodes], whose names are [names]. */
  private inner class ItemRow(
    context: Context,
    private val nodes: List<CommandMenus.Node>,
    private val names: List<CharSequence>,
    private val index: Int,
    private val node: CommandMenus.Node,
    private val name: CharSequence,
  ) : Preference(context) {
    init {
      key = rowKey(node)
      isPersistent = false
      isIconSpaceReserved = false
      title = name
      setOnPreferenceClickListener {
        showActions(nodes, names, index, node, name)
        true
      }
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
      super.onBindViewHolder(holder)
      // Rows are reused for other preferences, so every bind replaces all the actions.
      val row = holder.itemView
      setMoveActions(row, index, nodes.size, { names }) { move(nodes, index, it) }
      if (CommandMenus.destinations(context, prefs, place, node).isNotEmpty()) {
        val moveToText = getString(R.string.menu_move_to)
        ViewCompat.replaceAccessibilityAction(
          row,
          AccessibilityActionCompat(R.id.accessibility_custom_action_3, moveToText),
          moveToText,
        ) { _, _ ->
          moveTo(index, node)
          true
        }
      } else {
        ViewCompat.removeAccessibilityAction(row, R.id.accessibility_custom_action_3)
      }
      val removeText =
        getString(if (node is CommandMenus.Submenu) R.string.menu_delete else R.string.quick_settings_remove)
      ViewCompat.replaceAccessibilityAction(
        row,
        AccessibilityActionCompat(R.id.accessibility_custom_action_2, removeText),
        removeText,
      ) { _, _ ->
        if (node is CommandMenus.Submenu) {
          confirmDeleteSubmenu(index, node)
          true
        } else {
          remove(index, name)
        }
      }
    }
  }

  companion object {
    /** The argument with the ID of the menu. */
    const val ARG_MENU = "menu"

    /** The argument with the ID of the submenu, absent for the top of the menu. */
    const val ARG_PARENT = "parent"
  }
}

/** Custom menus: the menus the user made, and the button that makes another. */
class CustomMenusFragment : NotificationCodeFragment(R.string.title_pref_custom_menus) {

  override fun build(screen: PreferenceGroup) {
    screen.action(getString(R.string.menu_add_menu)) { addMenu() }
    for (menu in CommandMenus.custom(prefs)) {
      screen.link(menu.name, null, CommandMenuFragment::class.java) {
        putString(CommandMenuFragment.ARG_MENU, menu.id)
      }
    }
  }

  private fun addMenu() {
    askText(getString(R.string.menu_add_menu), hint = getString(R.string.menu_name)) { name, _, _ ->
      val trimmed = name.trim()
      if (trimmed.isEmpty()) {
        ""
      } else {
        CommandMenus.writeCustom(
          prefs,
          CommandMenus.custom(prefs) + CommandMenus.Menu(CommandMenus.newId(), trimmed, emptyList()),
        )
        rebuild()
        null
      }
    }
  }
}

/** Custom reading controls: the controls the user made, and the button that makes another. */
class CustomReadingControlsFragment :
  NotificationCodeFragment(R.string.title_pref_custom_reading_controls) {

  override fun build(screen: PreferenceGroup) {
    screen.action(getString(R.string.menu_add_reading_control)) { add() }
    for (control in CommandMenus.controls(prefs)) {
      screen.link(control.name, null, CommandMenuFragment::class.java) {
        putString(CommandMenuFragment.ARG_MENU, control.id)
      }
    }
  }

  private fun add() {
    askText(getString(R.string.menu_add_reading_control), hint = getString(R.string.menu_name)) { name, _, _ ->
      val trimmed = name.trim()
      if (trimmed.isEmpty()) {
        ""
      } else {
        CommandMenus.writeControls(
          prefs,
          CommandMenus.controls(prefs) + CommandMenus.Menu(CommandMenus.newControlId(), trimmed, emptyList()),
        )
        rebuild()
        null
      }
    }
  }
}

/**
 * The commands that can be added to a menu, by category. A double tap adds one, and the list stays
 * open to add more.
 */
abstract class AddCommandFragment : NotificationCodeFragment(R.string.edge_menu_add_command) {

  /** The key of the folder of commands this screen shows, or null for the list of folders. */
  private var folderKey: String? = null

  /** The list of folders, which a folder screen keeps in place of the folder it shows. */
  private var rootScreen: PreferenceScreen? = null

  // The key of the folder of commands that was opened, and its place in the list, focused again on
  // return from it.
  private var openedFolder: String? = null
  private var openedFolderIndex = -1

  override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
    folderKey = rootKey
    super.onCreatePreferences(savedInstanceState, rootKey)
    rootScreen = preferenceScreen
    AppShortcutActions.refresh(requireContext()) { if (isAdded) rebuild() }
  }

  /** A folder says its own name in the app bar, not the name of the list of folders. */
  override fun getTitle(): CharSequence =
    arguments?.getCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE) ?: super.getTitle()

  override fun onResume() {
    // The screen is built again on the list of folders, not on the folder it shows.
    rootScreen?.let { preferenceScreen = it }
    super.onResume()
    showFolder()
    showOpenedFolder()
  }

  /**
   * Opens the commands of [pref], a folder of commands, with the menu they are added to, and
   * remembers the folder and its place in the list, so that Back from it leaves focus on the folder.
   */
  override fun onPreferenceStartScreen(
    caller: PreferenceFragmentCompat,
    pref: PreferenceScreen,
  ): Boolean {
    openedFolder = pref.key
    openedFolderIndex =
      rootScreen?.let { screen ->
        (0 until screen.preferenceCount).indexOfFirst { screen.getPreference(it) === pref }
      } ?: -1
    val args =
      Bundle(arguments ?: Bundle()).apply {
        putString(SandFlyBaseFragment.ARG_ROOT_KEY, pref.key)
        putCharSequence(SandFlyBaseFragment.ARG_SCREEN_TITLE, pref.title)
      }
    return SandFlyBaseFragment.showFolder(this, args)
  }

  /**
   * After Back from a folder, focuses the folder it was opened from. A folder that is no longer in
   * the list, because its last command was added and the list came back by itself, is not there to
   * focus: the row that took its place is, and what the folder would have said is said here, as the
   * folder had no row left to say it on. When no category is left to add from, the picker closes
   * instead, and the screen it shows again says what the folder would have said.
   */
  private fun showOpenedFolder() {
    val key = openedFolder ?: return
    val index = openedFolderIndex
    val announcement = returningAnnouncement
    openedFolder = null
    openedFolderIndex = -1
    returningAnnouncement = null
    val screen = rootScreen ?: return
    val folder = screen.findPreference<Preference>(key)
    if (folder != null) {
      SettingsSearch.showRow(this, folder)
      return
    }
    if (screen.preferenceCount == 0) {
      // No category is left to add from, so the picker has nothing to show and closes, and the
      // screen it shows again says what the folder would have said.
      afterTheClick {
        if (announcement != null) NotificationCodeFragment.pendingAnnouncement = announcement
        // The Back the screen runs itself, noted as the activity notes the Backs it runs, so that
        // focus returns to the row that opened the picker.
        SandFlyService.onBackInOwnScreen()
        activity?.onBackPressedDispatcher?.onBackPressed()
      }
      return
    }
    val row =
      if (index >= 0) screen.getPreference(minOf(index, screen.preferenceCount - 1)) else null
    listView?.let { focusAfterLayout(it, row, announcement) }
  }

  /** Shows the folder of commands [folderKey] as the whole screen, or the list of folders. */
  private fun showFolder() {
    val key = folderKey ?: return
    val folder = rootScreen?.findPreference<Preference>(key)
    if (folder is PreferenceScreen) {
      preferenceScreen = folder
    }
  }

  /** The values of the commands that aren't listed. */
  protected abstract fun leftOut(context: Context): Set<String>

  /** Adds [command], which [row] of [group] lists. */
  protected abstract fun add(group: PreferenceGroup, row: Preference, command: Commands.Command)

  override fun build(screen: PreferenceGroup) {
    val context = requireContext()
    val leftOut = leftOut(context)
    for (category in Commands.categories(context)) {
      // Each category is a folder that opens onto its commands. A screen that shows one folder
      // makes only that folder's commands.
      val key = "$CATEGORY_KEY_PREFIX${category.titleRes}"
      if (folderKey != null && folderKey != key) continue
      val folder =
        preferenceManager.createPreferenceScreen(context).apply {
          this.key = key
          setTitle(category.titleRes)
          isIconSpaceReserved = false
        }
      screen.addPreference(folder)
      if (category.groups.isEmpty()) {
        addRows(folder, category.commands, leftOut, inGroup = false)
      } else {
        // A category with groups, such as Scripts, lists each group under its own heading.
        for (part in category.groups) {
          if (part.commands.all { it.value in leftOut }) continue
          val sub =
            AccessibilitySuitePreferenceCategory(context).apply {
              // Named with this: key is also the name of the folder's key above.
              this.key = "$CATEGORY_KEY_PREFIX${category.titleRes}_${part.group.id}"
              setTitle(part.group.title)
              isIconSpaceReserved = false
            }
          folder.addPreference(sub)
          addRows(sub, part.commands, leftOut, inGroup = true)
          if (sub.preferenceCount == 0) folder.removePreference(sub)
        }
      }
      if (folder.preferenceCount == 0) {
        // A category whose commands are all in the menu already is not shown at all.
        screen.removePreference(folder)
      }
    }
  }

  /** Finds a command by its name, and adds it. */
  override fun createLiveSearch(): LiveSearch =
    LiveSearch(
      this,
      getString(android.R.string.search_go),
      R.plurals.settings_search_results,
      SettingsSearch.rowFinder(this, { it.key?.startsWith(ROW_KEY_PREFIX) == true }) { row ->
        row.onPreferenceClickListener?.onPreferenceClick(row)
      },
    )

  /**
   * Removes [row] of [group], the row of a command just added, moves focus to the row after it, or
   * to [group] when it was the last, and says [announcement]. While the search field lists commands,
   * focus moves to the command found after it. When the folder this screen shows has no command
   * left, the list of folders is shown again instead, as Back shows it.
   */
  protected fun removeRow(group: PreferenceGroup, row: Preference, announcement: String) {
    val index = (0 until group.preferenceCount).indexOfFirst { group.getPreference(it) == row }
    group.removePreference(row)
    if (folderIsEmpty()) {
      // The folder this screen shows has no command left, so the list of folders is shown again, as
      // Back shows it, and says what the folder would have said.
      afterTheClick {
        returningAnnouncement = announcement
        activity?.onBackPressedDispatcher?.onBackPressed()
      }
      return
    }
    val search = liveSearch
    if (search != null && search.isShowingResults) {
      search.refresh(announcement)
      return
    }
    val next = group.takeIf { it.preferenceCount > 0 }?.getPreference(minOf(index, group.preferenceCount - 1))
    listView?.let { focusAfterLayout(it, next ?: group, announcement) }
  }

  /**
   * Runs [action] once the click that asks for it has finished, on the next loop of the main thread.
   * A Back run inside the click re-enters the fragment manager while it is still running the click's
   * transaction, so the screens this picker leaves go on the next loop, and not at all when this
   * screen has gone by then.
   */
  private fun afterTheClick(action: () -> Unit) {
    Handler(Looper.getMainLooper()).post { if (isAdded) action() }
  }

  /**
   * Whether the folder this screen shows has no command left, so that the list of folders is shown
   * again in its place. A folder screen always has the list of folders behind it.
   */
  private fun folderIsEmpty(): Boolean {
    if (folderKey == null) return false
    val folder = preferenceScreen ?: return false
    return rowCount(folder) == 0 && parentFragmentManager.backStackEntryCount > 0
  }

  /** The rows [group] shows, which are its commands and not its headings. */
  private fun rowCount(group: PreferenceGroup): Int {
    var rows = 0
    for (index in 0 until group.preferenceCount) {
      val preference = group.getPreference(index)
      rows += if (preference is PreferenceGroup) rowCount(preference) else 1
    }
    return rows
  }

  /**
   * Adds a row to [group] for each of [commands] not in [leftOut], named
   * [Commands.Command.labelInGroup] when [inGroup]. Search finds each row by
   * [Commands.Command.label].
   */
  private fun addRows(
    group: PreferenceGroup,
    commands: List<Commands.Command>,
    leftOut: Set<String>,
    inGroup: Boolean,
  ) {
    for (command in commands) {
      if (command.value in leftOut) continue
      group.addPreference(
        Preference(group.context).apply {
          key = "$ROW_KEY_PREFIX${command.value}"
          isPersistent = false
          isIconSpaceReserved = false
          title = if (inGroup) command.labelInGroup else command.label
          if (inGroup) {
            extras.putString(SettingsSearch.EXTRA_SEARCH_NAME, command.label)
          }
          setOnPreferenceClickListener {
            add(group, this, command)
            true
          }
        }
      )
    }
  }

  private companion object {
    /** The start of the keys of the categories, which the state of each is kept under. */
    const val CATEGORY_KEY_PREFIX = "pref_menu_add_"

    /** The start of the keys of the commands' rows. */
    const val ROW_KEY_PREFIX = "pref_menu_add_row_"

    /**
     * What a folder screen has to say when it returns to the list of folders by itself, because its
     * last command was added, for the list to say instead: the folder it would have said it on is
     * gone by then.
     */
    var returningAnnouncement: String? = null
  }
}

/** The commands that can be added to the SandFly menu or a custom menu, without those in it. */
class MenuAddCommandFragment : AddCommandFragment() {

  private val place: Place by lazy {
    Place(
      arguments?.getString(CommandMenuFragment.ARG_MENU) ?: CommandMenus.SANDFLY_MENU,
      arguments?.getString(CommandMenuFragment.ARG_PARENT),
    )
  }

  override fun leftOut(context: Context): Set<String> =
    CommandMenus.children(context, prefs, place)
      .mapNotNull { (it as? CommandMenus.Command)?.value }
      .toSet() + CommandMenus.commandOf(place.menuId)

  override fun add(group: PreferenceGroup, row: Preference, command: Commands.Command) {
    val context = requireContext()
    CommandMenus.setChildren(
      context,
      prefs,
      place,
      CommandMenus.children(context, prefs, place) + CommandMenus.Command(command.value),
    )
    removeRow(group, row, getString(R.string.quick_settings_added, command.label))
  }
}
