// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.audioplayer.impl.content

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import kotlin.test.Test

class CoverContentProviderValidationTest {

  @Test
  fun `parseCoverUriRequest accepts valid item and author URIs`() {
    assertThat(
      CoverContentProvider.parseCoverUriRequest(listOf("items", "li_abc-123_XYZ"), null),
    ).isEqualTo("items" to "li_abc-123_XYZ")

    assertThat(
      CoverContentProvider.parseCoverUriRequest(listOf("authors", "au_550e8400-e29b-41d4-a716-446655440000"), ""),
    ).isEqualTo("authors" to "au_550e8400-e29b-41d4-a716-446655440000")
  }

  @Test
  fun `parseCoverUriRequest rejects traversal, query injection, wrong type, and extra segments`() {
    assertThat(CoverContentProvider.parseCoverUriRequest(listOf("items", "../users"), null)).isNull()
    assertThat(CoverContentProvider.parseCoverUriRequest(listOf("items", "abc/def"), null)).isNull()
    assertThat(CoverContentProvider.parseCoverUriRequest(listOf("items", "abc?raw=1"), null)).isNull()
    assertThat(CoverContentProvider.parseCoverUriRequest(listOf("items", "abc#frag"), null)).isNull()
    assertThat(CoverContentProvider.parseCoverUriRequest(listOf("items", "abc"), "ts=1")).isNull()
    assertThat(CoverContentProvider.parseCoverUriRequest(listOf("items", "abc", "extra"), null)).isNull()
    assertThat(CoverContentProvider.parseCoverUriRequest(listOf("playlists", "abc"), null)).isNull()
    assertThat(CoverContentProvider.parseCoverUriRequest(listOf("items", ""), null)).isNull()
    assertThat(CoverContentProvider.parseCoverUriRequest(listOf("items", "a".repeat(129)), null)).isNull()
  }

  @Test
  fun `hasValidImageMagic recognizes standard image formats and rejects JSON or HTML`() {
    val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
    val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    val gif = "GIF89a".encodeToByteArray()
    val webp = "RIFF\u0000\u0000\u0000\u0000WEBP".encodeToByteArray()
    val avif = "\u0000\u0000\u0000\u0018ftypavif".encodeToByteArray()
    val json = """{"id":"secret"}""".encodeToByteArray()
    val html = "<html><body>".encodeToByteArray()

    assertThat(CoverContentProvider.hasValidImageMagic(jpeg, jpeg.size)).isTrue()
    assertThat(CoverContentProvider.hasValidImageMagic(png, png.size)).isTrue()
    assertThat(CoverContentProvider.hasValidImageMagic(gif, gif.size)).isTrue()
    assertThat(CoverContentProvider.hasValidImageMagic(webp, webp.size)).isTrue()
    assertThat(CoverContentProvider.hasValidImageMagic(avif, avif.size)).isTrue()

    assertThat(CoverContentProvider.hasValidImageMagic(json, json.size)).isFalse()
    assertThat(CoverContentProvider.hasValidImageMagic(html, html.size)).isFalse()
    assertThat(CoverContentProvider.hasValidImageMagic(byteArrayOf(0xFF.toByte()), 1)).isFalse()
  }
}
