//
// MIT License
//
// Copyright (c) 2016-present, Critical Blue Ltd.
//
// Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files
// (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge,
// publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so,
// subject to the following conditions:
//
// The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
//
// THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF
// MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR
// ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH
// THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

package io.approov.shapes

import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.Url
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** The colour of the status pill: 2xx, 4xx and 5xx, or no response. */
enum class Tone { OK, ERROR, NETWORK }

/** The graphic on the stage. */
enum class Graphic { IDLE, HELLO, CIRCLE, SQUARE, TRIANGLE, RECTANGLE, REJECTED, OFFLINE }

/** A response from the Shapes API: the status, the body as text and the X-Request-ID header. */
data class ShapesResponse(val status: Int, val body: String?, val requestIdHeader: String?)

/**
 * What the app shows after one request: the stage graphic and the result card. The Android and iOS apps draw it.
 *
 * [logStatus] is the HTTP status, or "no-response" or "not-sent", for the log line.
 * [installSignature] is message_signature.install from a shape response, if it had one.
 */
data class Outcome(
    val graphic: Graphic,
    val pill: String,
    val tone: Tone,
    val title: String,
    val code: String? = null,
    val body: String? = null,
    val hint: String? = null,
    val requestId: String? = null,
    val logStatus: String,
    val isShape: Boolean = false,
    val installSignature: String? = null,
) {
    /** The log line developers paste into support tickets, for example "Shapes GET /v3/shapes 400 token_missing 6e91b433-...". */
    fun logLine(path: String): String = "Shapes GET $path $logStatus ${code ?: "-"} ${requestId ?: "-"}"

    companion object {
        /** Each request gives up after this many seconds. */
        const val TIMEOUT_SECONDS = 15L

        internal const val TIMEOUT_MESSAGE = "The request timed out after $TIMEOUT_SECONDS seconds."
        private const val HINT_NO_ERROR = "Check that the URL is https://shapes.approov.io and nothing between the app and the API blocks the request."
        private const val HINT_SERVER = "Try again. If it keeps failing, send the request ID to Approov support."
        private const val HINT_NO_RESPONSE = "Check that the device is online and the URL is https://shapes.approov.io. A proxy can also cause this."
        private const val HINT_APPROOV_NETWORK = "Check that the device is online, then try again."
        private const val HINT_PINNING = "A proxy such as Charles or mitmproxy is intercepting the traffic, or the API's certificate changed. Turn the proxy off and try again."
        private const val HINT_SETUP = "Check the Approov setup steps in this quickstart's README: the config string, and that the SDK starts before the first request."

        /** The path of a URL without a trailing slash, for example "/v3/shapes". */
        fun pathOf(url: String): String {
            val path = try { Url(url).encodedPath } catch (e: Exception) { "" }
            return path.trimEnd('/').ifEmpty { "/" }
        }

        /**
         * Turns a response from the Shapes API into an outcome. The body is read whatever the status:
         * shape, status and message_signature on success, and the error object on a rejection.
         */
        fun fromResponse(hello: Boolean, response: ShapesResponse): Outcome {
            val status = response.status
            val json = parseObject(response.body)
            val error = json?.get("error") as? JsonObject
            val requestId = error.string("request_id") ?: response.requestIdHeader?.takeIf { it.isNotBlank() }
            val pill = status.toString()

            if (status in 200..299) {
                if (hello) {
                    return Outcome(Graphic.HELLO, pill, Tone.OK, "Connected", body = "The app reached shapes.approov.io.",
                        requestId = requestId, logStatus = pill)
                }
                val shape = json.string("shape")
                val graphic = when (shape?.lowercase()) {
                    "circle" -> Graphic.CIRCLE
                    "square" -> Graphic.SQUARE
                    "triangle" -> Graphic.TRIANGLE
                    "rectangle" -> Graphic.RECTANGLE
                    else -> null
                }
                val install = (json?.get("message_signature") as? JsonObject).string("install")
                return if (graphic != null) {
                    val name = shape!!.lowercase().replaceFirstChar { it.titlecase() }
                    Outcome(graphic, pill, Tone.OK, name, body = json.string("status"), requestId = requestId,
                        logStatus = pill, isShape = true, installSignature = install)
                } else {
                    Outcome(Graphic.IDLE, pill, Tone.OK, shape ?: "Unknown shape", body = if (shape != null) "Unknown shape" else null,
                        requestId = requestId, logStatus = pill, isShape = true, installSignature = install)
                }
            }

            if (status >= 500) {
                return Outcome(Graphic.REJECTED, pill, Tone.ERROR, "The server failed", code = error.string("code"),
                    hint = HINT_SERVER, requestId = requestId, logStatus = pill)
            }

            if (error != null) {
                val reason = error.string("reason")?.replaceFirstChar { it.titlecase() } ?: "Request rejected"
                return Outcome(Graphic.REJECTED, pill, Tone.ERROR, reason, code = error.string("code"),
                    hint = error.string("hint"), requestId = requestId, logStatus = pill)
            }
            return Outcome(Graphic.REJECTED, pill, Tone.ERROR, json.string("status") ?: "Request rejected",
                hint = HINT_NO_ERROR, requestId = requestId, logStatus = pill)
        }

        /**
         * Turns a request that got no response into an outcome. The platform code finds the Approov errors and
         * pinning failures (see Platform.kt in androidMain and iosMain). Anything else is "No response".
         */
        fun fromFailure(e: Throwable): Outcome {
            platformFailure(e)?.let { return it }
            val timedOut = e is TimeoutCancellationException || e is HttpRequestTimeoutException ||
                e is ConnectTimeoutException || e is SocketTimeoutException
            val body = if (timedOut) TIMEOUT_MESSAGE else platformMessage(e)
            return Outcome(Graphic.OFFLINE, "No response", Tone.NETWORK, "Couldn't reach the server", body = body,
                hint = HINT_NO_RESPONSE, logStatus = "no-response")
        }

        /** The device failed Approov's checks: the hint gives the ARC, and the rejection reasons if the account has them on. */
        internal fun approovRejection(message: String, arc: String?, reasons: String?): Outcome {
            val hint = buildString {
                append("ARC: ").append(arc ?: "-").append(". ")
                if (!reasons.isNullOrBlank()) append("Rejection reasons: ").append(reasons).append(". ")
                append("Send the ARC to Approov support to find out why.")
            }
            return notSent(Graphic.REJECTED, Tone.ERROR, "The device failed Approov's checks", message, hint)
        }

        /** Approov could not reach its own service. */
        internal fun approovNetwork(message: String): Outcome =
            notSent(Graphic.OFFLINE, Tone.NETWORK, "Approov couldn't reach its service", message, HINT_APPROOV_NETWORK)

        /** Approov's pinning check refused the connection. */
        internal fun approovPinning(message: String): Outcome =
            notSent(Graphic.REJECTED, Tone.ERROR, "The connection failed Approov's pinning check", message, HINT_PINNING)

        /** Any other Approov error. */
        internal fun approovSetup(message: String): Outcome =
            notSent(Graphic.REJECTED, Tone.ERROR, "Approov isn't set up correctly", message, HINT_SETUP)

        private fun notSent(graphic: Graphic, tone: Tone, title: String, body: String, hint: String) =
            Outcome(graphic, "Not sent", tone, title, body = body, hint = hint, logStatus = "not-sent")

        // A body that is not a JSON object counts as having no error object
        private fun parseObject(body: String?): JsonObject? = try {
            if (body.isNullOrBlank()) null else Json.parseToJsonElement(body) as? JsonObject
        } catch (e: Exception) {
            null
        }

        private fun JsonObject?.string(name: String): String? =
            (this?.get(name) as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotEmpty() }
    }
}
