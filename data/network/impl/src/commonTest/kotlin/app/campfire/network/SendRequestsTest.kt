// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.network

import assertk.assertThat
import assertk.assertions.isInstanceOf
import assertk.assertions.isSameInstanceAs
import assertk.assertions.isTrue
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException

class SendRequestsTest {

  @Test
  fun trySendRequestRethrowsCancellationException() = runTest {
    val cancellation = CancellationException("cancelled")

    val thrown = assertFailsWith<CancellationException> {
      trySendRequest<String>(context = Dispatchers.Unconfined) {
        throw cancellation
      }
    }

    assertThat(thrown).isSameInstanceAs(cancellation)
  }

  @Test
  fun trySendRequestReturnsFailureForIOException() = runTest {
    val ioError = IOException("network down")

    val result = trySendRequest<String>(context = Dispatchers.Unconfined) {
      throw ioError
    }

    assertThat(result.isFailure).isTrue()
    assertThat(result.exceptionOrNull()).isSameInstanceAs(ioError)
  }

  @Test
  fun trySendRequestReturnsFailureForUnexpectedThrowable() = runTest {
    val result = trySendRequest<String>(context = Dispatchers.Unconfined) {
      throw IllegalStateException("boom")
    }

    assertThat(result.isFailure).isTrue()
    assertThat(result.exceptionOrNull()!!).isInstanceOf<IllegalStateException>()
  }
}
