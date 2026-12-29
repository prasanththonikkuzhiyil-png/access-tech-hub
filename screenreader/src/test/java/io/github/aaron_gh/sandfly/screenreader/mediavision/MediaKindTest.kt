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

package io.github.aaron_gh.sandfly.screenreader.mediavision

import io.github.aaron_gh.sandfly.screenreader.mediavision.MediaKind.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What a shared file is, from its type and its name. */
class MediaKindTest {
  @Test
  fun aPictureIsAPictureByTypeOrByName() {
    assertEquals(Kind.IMAGE, MediaKind.kindOf("image/jpeg", "photo.jpg"))
    assertEquals(Kind.IMAGE, MediaKind.kindOf("image/*", null))
    assertEquals(Kind.IMAGE, MediaKind.kindOf(null, "scan.PNG"))
    assertEquals(Kind.IMAGE, MediaKind.kindOf("application/octet-stream", "holiday.heic"))
  }

  @Test
  fun aVideoIsAVideo() {
    assertEquals(Kind.VIDEO, MediaKind.kindOf("video/mp4", "clip.mp4"))
    assertEquals(Kind.VIDEO, MediaKind.kindOf(null, "recording.webm"))
    assertEquals(Kind.VIDEO, MediaKind.kindOf("application/octet-stream", "movie.mkv"))
  }

  @Test
  fun aRecordingIsARecording() {
    assertEquals(Kind.AUDIO, MediaKind.kindOf("audio/mpeg", "song.mp3"))
    assertEquals(Kind.AUDIO, MediaKind.kindOf(null, "voice.ogg"))
    assertEquals(Kind.AUDIO, MediaKind.kindOf("audio/mp4", "note.m4a"))
  }

  @Test
  fun aDocumentIsNotMedia() {
    assertNull(MediaKind.kindOf("application/pdf", "report.pdf"))
    assertNull(MediaKind.kindOf("text/plain", "notes.txt"))
    assertNull(MediaKind.kindOf(null, null))
  }

  @Test
  fun aMissingTypeIsFilledFromTheName() {
    assertEquals("image/jpeg", MediaKind.typeFor(Kind.IMAGE, null, "a.jpg"))
    assertEquals("image/heic", MediaKind.typeFor(Kind.IMAGE, "application/octet-stream", "a.heic"))
    assertEquals("video/webm", MediaKind.typeFor(Kind.VIDEO, null, "a.webm"))
    assertEquals("audio/mp4", MediaKind.typeFor(Kind.AUDIO, null, "a.m4a"))
    assertEquals("audio/wav", MediaKind.typeFor(Kind.AUDIO, "audio/wav", "a.bin"))
  }
}
