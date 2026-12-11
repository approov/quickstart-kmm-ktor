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

import io.ktor.client.engine.darwin.DarwinHttpRequestException
import platform.Foundation.NSError
import platform.Foundation.NSLog
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLErrorServerCertificateHasBadDate
import platform.Foundation.NSURLErrorServerCertificateHasUnknownRoot
import platform.Foundation.NSURLErrorServerCertificateNotYetValid
import platform.Foundation.NSURLErrorServerCertificateUntrusted

internal actual val QUICKSTART_ID: String = "quickstart-kmm-ktor/ios"

internal actual fun logShapes(line: String) {
    // the line is the format, so a Kotlin string is never passed as a C variadic argument
    NSLog(line.replace("%", "%%"))
}

/**
 * Ktor wraps the NSError from the session in DarwinHttpRequestException. The Approov session reports its own
 * errors in the "approov" domain, with the kind in userInfo["type"], and a refused pin as
 * NSURLErrorServerCertificateUntrusted with a message that starts "Approov pinning".
 */
internal actual fun platformFailure(e: Throwable): Outcome? {
    val error = nsError(e) ?: return null
    val message = error.localizedDescription
    if (error.domain == "approov") {
        val info = error.userInfo
        return when (info["type"] as? String) {
            "rejection" -> Outcome.approovRejection(
                (info["message"] as? String) ?: message, info["rejectionARC"] as? String, info["rejectionReasons"] as? String)
            "network" -> Outcome.approovNetwork(message)
            else -> Outcome.approovSetup(message)
        }
    }
    val certificateCodes = listOf(NSURLErrorServerCertificateUntrusted, NSURLErrorServerCertificateHasBadDate,
        NSURLErrorServerCertificateHasUnknownRoot, NSURLErrorServerCertificateNotYetValid)
    if (error.domain == NSURLErrorDomain && error.code in certificateCodes && message.startsWith("Approov pinning")) {
        return Outcome.approovPinning(message)
    }
    return null
}

internal actual fun platformMessage(e: Throwable): String =
    nsError(e)?.localizedDescription ?: e.message?.takeIf { it.isNotBlank() } ?: (e::class.simpleName ?: "Error")

private fun nsError(e: Throwable): NSError? =
    generateSequence(e) { it.cause }.take(8).filterIsInstance<DarwinHttpRequestException>().firstOrNull()?.origin
