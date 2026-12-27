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

package io.github.aaron_gh.sandfly.screenreader.focusmanagement

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Checks when an item focused while a list still scrolls is being carried off the screen. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KeepOnScreenTest {
  @Test
  fun anItemShownWholeIsNotLeaving() {
    assertFalse(FocusProcessorForLogicalNavigation.isLeavingScreen(true, 200, 200))
  }

  @Test
  fun anItemThatGrewIsNotLeaving() {
    assertFalse(FocusProcessorForLogicalNavigation.isLeavingScreen(true, 260, 200))
  }

  @Test
  fun anItemTheListCutsOffIsLeaving() {
    assertTrue(FocusProcessorForLogicalNavigation.isLeavingScreen(true, 120, 200))
    assertTrue(FocusProcessorForLogicalNavigation.isLeavingScreen(true, 0, 200))
  }

  @Test
  fun anItemOffTheScreenIsLeaving() {
    assertTrue(FocusProcessorForLogicalNavigation.isLeavingScreen(false, 0, 200))
    assertTrue(FocusProcessorForLogicalNavigation.isLeavingScreen(false, 200, 200))
  }
}
