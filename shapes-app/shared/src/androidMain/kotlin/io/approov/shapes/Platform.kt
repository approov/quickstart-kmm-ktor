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

import android.util.Log
import javax.net.ssl.SSLPeerUnverifiedException

internal actual val QUICKSTART_ID: String = "quickstart-kmm-ktor/android"

internal actual fun logShapes(line: String) {
    Log.i("Shapes", line)
}

/**
 * Approov errors are matched by class name, so this file builds before the Approov service layer is added to
 * the app. Ktor passes the service layer's exceptions through as they are.
 */
internal actual fun platformFailure(e: Throwable): Outcome? {
    if (causes(e).any { it is SSLPeerUnverifiedException }) {
        return Outcome.approovPinning(platformMessage(e))
    }
    val approov = causes(e).mapNotNull { t -> approovKind(t)?.let { it to t } }.minByOrNull { it.first.ordinal }
        ?: return null
    val t = approov.second
    val message = platformMessage(t)
    return when (approov.first) {
        ApproovKind.REJECTION -> Outcome.approovRejection(message, call(t, "getARC"), call(t, "getRejectionReasons"))
        ApproovKind.NETWORK -> Outcome.approovNetwork(message)
        ApproovKind.OTHER -> Outcome.approovSetup(message)
    }
}

internal actual fun platformMessage(e: Throwable): String = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName

// The Approov service layer exceptions, most specific first
private enum class ApproovKind { REJECTION, NETWORK, OTHER }

private fun approovKind(t: Throwable): ApproovKind? {
    var c: Class<*>? = t.javaClass
    while (c != null) {
        when (c.name) {
            "io.approov.service.okhttp.ApproovRejectionException" -> return ApproovKind.REJECTION
            "io.approov.service.okhttp.ApproovNetworkException" -> return ApproovKind.NETWORK
            "io.approov.service.okhttp.ApproovException" -> return ApproovKind.OTHER
        }
        c = c.superclass
    }
    return null
}

private fun causes(e: Throwable): List<Throwable> = generateSequence(e) { it.cause }.take(8).toList()

private fun call(t: Throwable, getter: String): String? = try {
    (t.javaClass.getMethod(getter).invoke(t) as? String)?.takeIf { it.isNotBlank() }
} catch (e: ReflectiveOperationException) {
    null
}
