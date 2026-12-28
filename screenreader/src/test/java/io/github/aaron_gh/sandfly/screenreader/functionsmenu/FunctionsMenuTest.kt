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

package io.github.aaron_gh.sandfly.screenreader.functionsmenu

import io.github.aaron_gh.sandfly.screenreader.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Functions menu: its items, their commands, and what is available without a text field. */
class FunctionsMenuTest {

  @Test
  fun theEditingCommandsComeFirstInOrder() {
    // The rows above the folder: the editing commands, in the order the menu shows them.
    val commands = FunctionsMenu.ITEMS.takeWhile { it.folder == null }
    assertEquals(
      listOf(
        R.string.shortcut_clear_text,
        R.string.title_select_text,
        android.R.string.copy,
        R.string.shortcut_add_to_clipboard,
        android.R.string.paste,
        R.string.title_clipboard_history,
        R.string.title_favorites,
        R.string.granular_editing_title,
      ),
      commands.map { it.title },
    )
    assertEquals(
      listOf(
        R.string.shortcut_value_clear_text,
        R.string.shortcut_value_select_text,
        R.string.shortcut_value_copy,
        R.string.shortcut_value_add_to_clipboard,
        R.string.shortcut_value_paste,
        R.string.shortcut_value_clipboard_history,
        R.string.shortcut_value_favorites,
        R.string.shortcut_value_granular_editing,
      ),
      commands.map { it.command },
    )
  }

  @Test
  fun theVisionFolderIsInTheMenuBeforeTheBlacklistItem() {
    val folder = FunctionsMenu.ITEMS.single { it.folder == FunctionsMenu.Folder.VISION }
    assertEquals(R.string.title_functions_menu_vision, folder.title)
    assertNull(folder.command)
    assertEquals(
      listOf(R.string.shortcut_value_document_vision),
      FunctionsMenu.VISION.map { it.command },
    )
    // After the folders come only the blacklist item, which acts on what the menu opened on.
    assertEquals(
      listOf(R.string.shortcut_value_content_blacklist_add),
      FunctionsMenu.ITEMS.dropWhile { it.folder == null }
        .filter { it.command != null }
        .map { it.command },
    )
  }

  @Test
  fun theBlacklistItemActsOnTheItemTheMenuOpenedOn() {
    // The menu takes the app's focus, so this item is given what the menu kept, not the command.
    assertEquals(
      listOf(R.string.shortcut_value_content_blacklist_add),
      FunctionsMenu.ITEMS.filter { it.usesMenuFocus }.map { it.command },
    )
  }

  @Test
  fun onlyTheItemsThatActOnATextFieldNeedOne() {
    val needsField = FunctionsMenu.ITEMS.filter { it.needsTextField }.map { it.title }
    assertEquals(listOf(R.string.shortcut_clear_text, android.R.string.paste), needsField)
    for (item in FunctionsMenu.ITEMS) {
      assertEquals(
        "without a text field, ${item.title}",
        !item.needsTextField,
        FunctionsMenu.enabled(item.needsTextField, hasTextField = false),
      )
      assertTrue(FunctionsMenu.enabled(item.needsTextField, hasTextField = true))
    }
  }

  @Test
  fun theBottomButtonsAreInputCancelAndRecognition() {
    assertEquals(
      listOf(
        FunctionsMenu.BottomButton.INPUT,
        FunctionsMenu.BottomButton.CANCEL,
        FunctionsMenu.BottomButton.RECOGNITION,
      ),
      FunctionsMenu.BottomButton.entries.toList(),
    )
    assertEquals(R.string.functions_menu_input, FunctionsMenu.BottomButton.INPUT.title)
    assertEquals(R.string.functions_menu_cancel, FunctionsMenu.BottomButton.CANCEL.title)
    assertEquals(
      R.string.title_functions_menu_recognition,
      FunctionsMenu.BottomButton.RECOGNITION.title,
    )
  }

  @Test
  fun inputIsTheOnlyBottomButtonThatNeedsATextField() {
    assertTrue(FunctionsMenu.BottomButton.INPUT.needsTextField)
    assertFalse(FunctionsMenu.BottomButton.CANCEL.needsTextField)
    assertFalse(FunctionsMenu.BottomButton.RECOGNITION.needsTextField)
    assertFalse(FunctionsMenu.enabled(FunctionsMenu.BottomButton.INPUT.needsTextField, false))
    assertTrue(FunctionsMenu.enabled(FunctionsMenu.BottomButton.CANCEL.needsTextField, false))
  }

  @Test
  fun inputStartsDictationAndCancelIsBack() {
    assertEquals(R.string.shortcut_value_dictate, FunctionsMenu.BottomButton.INPUT.command)
    assertEquals(R.string.shortcut_value_back, FunctionsMenu.BottomButton.CANCEL.command)
    assertTrue(FunctionsMenu.BottomButton.RECOGNITION.opensRecognition)
  }

  @Test
  fun recognitionOffersTheScreenAndImageCommands() {
    assertEquals(
      listOf(
        R.string.shortcut_value_screen_overview,
        R.string.shortcut_value_read_text_on_screen,
        R.string.shortcut_value_ask_about_screen,
        R.string.shortcut_value_describe_image,
        R.string.shortcut_value_read_text_in_image,
        R.string.shortcut_value_ask_about_image,
      ),
      FunctionsMenu.RECOGNITION.map { it.command },
    )
  }
}
