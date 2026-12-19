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

package io.github.aaron_gh.sandfly.utils.input;

/**
 * The characters of Malayalam text as whole letters. A letter keeps its vowel sign or other mark,
 * and a virama joins the letter after it to the one before, so that a joined letter, such as ക്ഷ,
 * ന്ത or സ്ത്ര, is never cut in two.
 *
 * <p>The rules of the system's break iterator that keep a joined letter whole arrived with Android
 * 11, and Access Tech Screen Reader runs on Android 8 and later, so the characters of Malayalam are
 * put together here, from its code points, for the Select window and for moving by character.
 */
public final class MalayalamClusters {

  /** The first and last code points of the Malayalam block. */
  private static final int MALAYALAM_START = 0x0D00;
  private static final int MALAYALAM_END = 0x0D7F;

  /** The Malayalam virama, which joins the letter after it to the one before. */
  private static final int MALAYALAM_VIRAMA = 0x0D4D;

  private static final int ZERO_WIDTH_JOINER = 0x200D;
  private static final int ZERO_WIDTH_NON_JOINER = 0x200C;

  private MalayalamClusters() {}

  /** Whether {@code codePoint} is a Malayalam letter, mark or sign. */
  public static boolean isMalayalam(int codePoint) {
    return codePoint >= MALAYALAM_START && codePoint <= MALAYALAM_END;
  }

  /**
   * The end of the Malayalam cluster that starts at {@code start}: its letter, its vowel sign or
   * other mark, and the letters a virama joins to it, with the zero width joiner of a chillu.
   *
   * <p>A virama always binds the letter after it, whether it comes inside the cluster or first: a
   * cluster that starts with a virama, as one does after a zero width non-joiner, takes the letter
   * after it, so no piece begins with a virama on its own. A zero width non-joiner ends the cluster
   * instead, as it asks for the visible virama.
   */
  public static int end(String text, int start) {
    int index = start + Character.charCount(text.codePointAt(start));
    // The last code point that is not a joiner, which decides whether a letter joins the cluster.
    int significant = text.codePointAt(start);
    while (index < text.length()) {
      int codePoint = text.codePointAt(index);
      if (isMalayalamMark(codePoint)) {
        // A vowel sign or other mark belongs to the letter before it.
        index += Character.charCount(codePoint);
        significant = codePoint;
      } else if (codePoint == ZERO_WIDTH_JOINER) {
        // The joiner keeps a joined letter or a chillu whole, and decides nothing itself.
        index += Character.charCount(codePoint);
      } else if (codePoint == ZERO_WIDTH_NON_JOINER) {
        // The non-joiner asks for the visible virama, so the letter after it is not joined.
        return index + Character.charCount(codePoint);
      } else if (isMalayalam(codePoint) && isVirama(significant)) {
        // A virama joins the letter after it, through a joiner as well: ക്ഷ, and ന്‍.
        index += Character.charCount(codePoint);
        significant = codePoint;
      } else {
        break;
      }
    }
    return index;
  }

  /**
   * The start of the Malayalam cluster that {@code index} is inside, or {@code index} itself when
   * it is not inside one: at the start of a cluster, or in text that isn't Malayalam.
   */
  public static int start(String text, int index) {
    if (index <= 0 || index >= text.length()) {
      return index;
    }
    int start = index;
    // Back to the start of the run of Malayalam letters and marks that holds the index.
    while (start > 0 && isMalayalam(text.codePointBefore(start))) {
      start -= Character.charCount(text.codePointBefore(start));
    }
    // Forward a cluster at a time, until the cluster that holds the index.
    while (start < index) {
      int end = end(text, start);
      if (end > index) {
        return start;
      }
      if (end <= start) {
        return index;
      }
      start = end;
    }
    return index;
  }

  /** Whether {@code codePoint} is the Malayalam virama, which joins the letter after it. */
  private static boolean isVirama(int codePoint) {
    return codePoint == MALAYALAM_VIRAMA;
  }

  /**
   * Whether {@code codePoint} is a Malayalam mark that belongs to the letter before it. The marks
   * are listed one by one: U+0D4E is a letter, and U+0D4F, the sign para, stands on its own, so
   * neither may be taken in by the letter before it.
   */
  private static boolean isMalayalamMark(int codePoint) {
    switch (codePoint) {
      case 0x0D00: // combining anusvara above
      case 0x0D01: // candrabindu
      case 0x0D02: // anusvara
      case 0x0D03: // visarga
      case 0x0D3B: // vertical bar virama
      case 0x0D3C: // circular virama
      case 0x0D3E: // vowel sign aa
      case 0x0D3F: // vowel sign i
      case 0x0D40: // vowel sign ii
      case 0x0D41: // vowel sign u
      case 0x0D42: // vowel sign uu
      case 0x0D43: // vowel sign vocalic r
      case 0x0D44: // vowel sign vocalic rr
      case 0x0D46: // vowel sign e
      case 0x0D47: // vowel sign ee
      case 0x0D48: // vowel sign ai
      case 0x0D4A: // vowel sign o
      case 0x0D4B: // vowel sign oo
      case 0x0D4C: // vowel sign au
      case 0x0D4D: // virama
      case 0x0D57: // au length mark
      case 0x0D62: // vowel sign vocalic l
      case 0x0D63: // vowel sign vocalic ll
        return true;
      default:
        return false;
    }
  }
}
