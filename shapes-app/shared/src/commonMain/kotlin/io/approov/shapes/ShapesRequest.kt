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

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/** The two calls the app makes. ApplicationApi makes them with Ktor; the tests use a fake. */
interface ShapesApi {
    /** The path of the configured shapes URL, for example "/v3/shapes". */
    val shapesPath: String
    /** The path of the hello URL. */
    val helloPath: String
    suspend fun hello(): ShapesResponse
    suspend fun shape(): ShapesResponse
}

/**
 * The one request in flight, and the last result. It lives outside the activity and the view controller, so a
 * dark mode switch or a rotation neither loses the result nor lets a second request start. Use it on the main
 * thread only.
 *
 * [api] gives a new ShapesApi for each request, so the HTTP client is built again and gets the latest Approov
 * pins. [log] writes the log line.
 */
class ShapesRequest(
    private val scope: CoroutineScope,
    private val api: () -> ShapesApi = { ApplicationApi() },
    private val log: (String) -> Unit = ::logShapes,
) {
    /** The screen showing the requests. */
    interface Receiver {
        fun showLoading(hello: Boolean, path: String)
        fun showResult(path: String, outcome: Outcome, animate: Boolean)
    }

    private class Loading(val hello: Boolean, val path: String)

    private var loading: Loading? = null
    private var receiver: Receiver? = null
    private var last: Pair<String, Outcome>? = null

    /** True while a request is in flight. */
    val busy: Boolean get() = loading != null

    /** message_signature.install from the last shape response. A rejection leaves it as it was. */
    var installSignature: String? = null
        private set

    /** The path of the configured shapes URL, for the protection meter. */
    val shapesPath: String get() = api().shapesPath

    /** The protection meter for the configured shapes URL and the last shape response. */
    val protection: Protection get() = Protection.of(shapesPath, installSignature)

    /** Shows the last result and the request in flight, for example after the screen was recreated. */
    fun attach(r: Receiver) {
        receiver = r
        last?.let { (path, outcome) -> r.showResult(path, outcome, false) }
        loading?.let { r.showLoading(it.hello, it.path) }
    }

    fun detach(r: Receiver) {
        if (receiver === r) receiver = null
    }

    /** Calls /hello. Returns false and does nothing while a request is in flight. */
    fun sayHello(): Boolean = start(hello = true)

    /** Calls the configured shapes URL. Returns false and does nothing while a request is in flight. */
    fun getShape(): Boolean = start(hello = false)

    // Sends one request with a 15 second timeout over the whole call, the Approov token fetch included. It never retries.
    private fun start(hello: Boolean): Boolean {
        if (busy) return false
        val shapesApi = api()
        val path = if (hello) shapesApi.helloPath else shapesApi.shapesPath
        loading = Loading(hello, path)
        receiver?.showLoading(hello, path)
        scope.launch {
            val outcome = try {
                val response = withTimeout(Outcome.TIMEOUT_SECONDS * 1000) {
                    if (hello) shapesApi.hello() else shapesApi.shape()
                }
                Outcome.fromResponse(hello, response)
            } catch (e: TimeoutCancellationException) {
                Outcome.fromFailure(e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Outcome.fromFailure(e)
            }
            finish(path, outcome)
        }
        return true
    }

    private fun finish(path: String, outcome: Outcome) {
        log(outcome.logLine(path))
        loading = null
        // a shape response says whether the API checked a message signature; a rejection leaves the meter as it was
        if (outcome.isShape) installSignature = outcome.installSignature
        last = path to outcome
        receiver?.showResult(path, outcome, true)
    }

    companion object {
        /** The app's only instance. */
        val shared: ShapesRequest by lazy { ShapesRequest(CoroutineScope(SupervisorJob() + ApplicationDispatcher)) }
    }
}
