/*
 * Copyright (C) 2023 Google Inc.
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
package io.github.aaron_gh.sandfly.screenreader.compositor.hint;

import static io.github.aaron_gh.sandfly.screenreader.compositor.CompositorUtils.PRUNE_EMPTY;
import static io.github.aaron_gh.sandfly.utils.Role.ROLE_NUMBER_PICKER;

import android.content.Context;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import io.github.aaron_gh.sandfly.screenreader.blacklist.ContentBlacklist;
import io.github.aaron_gh.sandfly.screenreader.compositor.AccessibilityNodeFeedbackUtils;
import io.github.aaron_gh.sandfly.screenreader.compositor.CompositorUtils;
import io.github.aaron_gh.sandfly.screenreader.compositor.GlobalVariables;
import io.github.aaron_gh.sandfly.screenreader.scripting.Scripts;
import io.github.aaron_gh.sandfly.utils.AccessibilityNodeInfoUtils;
import io.github.aaron_gh.sandfly.utils.FormFactorUtils;
import io.github.aaron_gh.sandfly.utils.Role;
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides accessibility focused hints for feedback. The usage hint appends clickable hint,
 * long-clickable hint and node role hint for the accessibility focused node.
 */
public class AccessibilityFocusHint {

  private static final String TAG = "AccessibilityFocusHint";

  protected final Context context;
  protected final GlobalVariables globalVariables;
  private final NodeRoleHint roleHint;

  public AccessibilityFocusHint(Context context, GlobalVariables globalVariables) {
    this(context, globalVariables, new NodeRoleHint(context, globalVariables));
  }

  public AccessibilityFocusHint(
      Context context, GlobalVariables globalVariables, NodeRoleHint roleHint) {
    this.context = context;
    this.globalVariables = globalVariables;
    this.roleHint = roleHint;
  }

  public ClickableHint getClickableHint() {
    return roleHint.getClickableHint();
  }

  /**
   * Returns accessibility focused hints for feedback.
   *
   * <ul>
   *   The hint is composed of below elements:
   *   <li>1. Hint for adjustable child,
   *   <li>2. Node role hint,
   *   <li>3. Node actions hint that is high verbosity,
   * </ul>
   */
  public CharSequence getHint(AccessibilityNodeInfoCompat node) {
    return getHint(node, /* requireFocus= */ true);
  }

  /**
   * Returns the hint for {@code node}. With {@code requireFocus} false the hint is assembled for the
   * item it is given even when that item does not hold accessibility focus, which is what the
   * content blacklist asks for: it describes the item the command was run on, and the menu that ran
   * it has taken the focus by then. The speech path keeps asking for the focused form.
   */
  public CharSequence getHint(AccessibilityNodeInfoCompat node, boolean requireFocus) {
    StringBuilder logString = new StringBuilder();
    List<CharSequence> joinList = new ArrayList<>();
    boolean enableUsageHint = globalVariables.getUsageHintEnabled();
    boolean isEnabled = node.isEnabled();
    boolean isAccessibilityFocused = node.isAccessibilityFocused();
    logString
        .append(String.format("enableUsageHint=%s", enableUsageHint))
        .append(String.format(", isEnabled=%s", isEnabled))
        .append(String.format(", isAccessibilityFocused=%s", isAccessibilityFocused));
    if (enableUsageHint && isEnabled && (!requireFocus || isAccessibilityFocused)) {
      CharSequence scriptHint = Scripts.ruleHint(node);
      if (scriptHint != null) {
        // A script's hint is what the item is read with, so an entry for the hint as it is read
        // drops it as well.
        if (ContentBlacklist.isSpokenHintSilenced(node, scriptHint)) {
          LogUtils.v(TAG, "    getHint: script hint not said, the content blacklist drops it");
          return "";
        }
        return scriptHint;
      }
      // Prepare hint for adjustable child.
      CharSequence hintForAdjustableChild = getHintForAdjustableChild(node, globalVariables);
      logString.append(String.format("\n    hintForAdjustableChild={%s}", hintForAdjustableChild));
      joinList.add(hintForAdjustableChild);

      // Prepare hint for the node role.
      CharSequence nodeRoleHint = roleHint.getHint(node);
      logString.append(String.format("\n    nodeRoleHint={%s}", nodeRoleHint));
      joinList.add(nodeRoleHint);

      // Prepare node actions hint that is in high verbosity.
      CharSequence nodeActionsHintHighVerbosity =
          AccessibilityNodeFeedbackUtils.getHintForNodeActions(node, context, globalVariables);
      logString.append(
          String.format("\n    nodeActionsHintHighVerbosity={%s}", nodeActionsHintHighVerbosity));
      joinList.add(nodeActionsHintHighVerbosity);

      LogUtils.v(TAG, "    getHint: %s", logString);
      LogUtils.v(TAG, "    isLongClickable: %s", node.isLongClickable());
      CharSequence hint =
          CompositorUtils.joinCharSequences(
              joinList, CompositorUtils.getSeparator(), PRUNE_EMPTY);
      // An entry for the hint as it is read keeps all of it from being said, so that the item says
      // only its name and its type.
      if (ContentBlacklist.isSpokenHintSilenced(node, hint)) {
        LogUtils.v(TAG, "    getHint: not said, the content blacklist drops it");
        return "";
      }
      return hint;
    }
    LogUtils.v(TAG, "    getHint: %s", logString);
    return "";
  }

  private static CharSequence getHintForAdjustableChild(
      AccessibilityNodeInfoCompat node, GlobalVariables globalVariables) {
    if (isValidAdjustableNode(node)) {
      return globalVariables.getGlobalAdjustableHint();
    } else if (isValidAdjustableNodeForWear(node)) {
      return globalVariables.getWearInputFocusedAdjustableHint();
    }
    return "";
  }

  private static boolean isValidAdjustableNode(AccessibilityNodeInfoCompat node) {
    AccessibilityNodeInfoCompat parentNode = node.getParent();
    if (parentNode == null) {
      LogUtils.w(TAG, "getHintForAdjustableChild: error  Parent node is null.");
      return false;
    }
    int role = Role.getRole(parentNode);
    return role == ROLE_NUMBER_PICKER
        && (AccessibilityNodeInfoUtils.supportsAction(
                parentNode, AccessibilityNodeInfoCompat.ACTION_SCROLL_BACKWARD)
            || AccessibilityNodeInfoUtils.supportsAction(
                parentNode, AccessibilityNodeInfoCompat.ACTION_SCROLL_FORWARD));
  }

  private static boolean isValidAdjustableNodeForWear(AccessibilityNodeInfoCompat node) {
    if (!FormFactorUtils.isAndroidWear()) {
      return false;
    }
    if (node == null) {
      LogUtils.w(TAG, "isValidAdjustableNodeForWear: node is null");
      return false;
    }
    int role = Role.getRole(node);
    return role == ROLE_NUMBER_PICKER && node.isFocused();
  }
}
