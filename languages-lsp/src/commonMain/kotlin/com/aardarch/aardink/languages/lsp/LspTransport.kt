/*
 * Copyright 2026 Aardarch
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.aardarch.aardink.languages.lsp

import kotlinx.coroutines.channels.Channel

/**
 * Bi-directional transport interface for raw LSP JSON-RPC payloads.
 */
public interface LspTransport {

    /**
     * Sends a raw JSON payload.
     *
     * Framing is the implementation's business, not part of this contract: a stream transport
     * prefixes `Content-Length` headers, a WebSocket sends one payload per frame and needs no
     * framing at all.
     *
     * A write that can no longer reach the server may fail with any exception — an `IOException`
     * from a stream, a `ClosedSendChannelException` from a channel closed underneath it, or
     * whatever a custom transport throws. [LspClient] treats every non-cancellation failure as the
     * connection ending, so implementations need not normalise their errors.
     */
    public suspend fun sendPayload(jsonPayload: String)

    /**
     * Receives the next raw JSON payload, with any framing already stripped.
     * Returns null when the stream/channel is closed.
     */
    public suspend fun receivePayload(): String?

    /**
     * Closes the transport. [LspClient] calls this exactly once per connection, never while holding
     * its own lock, and on the thread that ended the connection: for `stop()`, the caller's. So it
     * should not wait for long on a read or write that a hung server is holding up.
     */
    public fun close()
}

/**
 * In-memory channel transport for testing or in-process coroutine servers. Fully portable —
 * unlike `StreamLspTransport` (JVM/Android only, in `jvmAndAndroidMain`), this is also the
 * escape hatch a wasmJs host can build its own transport around, alongside
 * `WebSocketLspTransport`.
 */
public class ChannelLspTransport : LspTransport {
    public val sendChannel: Channel<String> = Channel<String>(Channel.UNLIMITED)
    public val receiveChannel: Channel<String> = Channel<String>(Channel.UNLIMITED)

    override suspend fun sendPayload(jsonPayload: String) {
        sendChannel.send(jsonPayload)
    }

    override suspend fun receivePayload(): String? = try {
        receiveChannel.receive()
    } catch (_: Exception) {
        null
    }

    override fun close() {
        sendChannel.close()
        receiveChannel.close()
    }
}
