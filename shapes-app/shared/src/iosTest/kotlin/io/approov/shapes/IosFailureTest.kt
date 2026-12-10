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
import platform.Foundation.NSLocalizedDescriptionKey
import platform.Foundation.NSURLErrorCannotConnectToHost
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLErrorServerCertificateUntrusted
import kotlin.test.Test
import kotlin.test.assertEquals

class IosFailureTest {
    private fun failure(domain: String, code: Long, info: Map<Any?, Any?>) =
        Outcome.fromFailure(DarwinHttpRequestException(NSError.errorWithDomain(domain, code, info)))

    @Test
    fun approovRejection() {
        val o = failure("approov", 499, mapOf(NSLocalizedDescriptionKey to "rejected", "type" to "rejection",
            "message" to "rejected", "rejectionARC" to "ABCDEFGHIJ", "rejectionReasons" to ""))
        assertEquals("Not sent", o.pill)
        assertEquals("The device failed Approov's checks", o.title)
        assertEquals("rejected", o.body)
        assertEquals("ARC: ABCDEFGHIJ. Send the ARC to Approov support to find out why.", o.hint)
    }

    @Test
    fun approovNetwork() {
        val o = failure("approov", 499, mapOf(NSLocalizedDescriptionKey to "no network", "type" to "network"))
        assertEquals("Approov couldn't reach its service", o.title)
        assertEquals(Tone.NETWORK, o.tone)
    }

    @Test
    fun approovOther() {
        val o = failure("approov", 499, mapOf(NSLocalizedDescriptionKey to "not initialized", "type" to "general"))
        assertEquals("Approov isn't set up correctly", o.title)
    }

    @Test
    fun approovPinning() {
        val o = failure(NSURLErrorDomain!!, NSURLErrorServerCertificateUntrusted,
            mapOf(NSLocalizedDescriptionKey to "Approov pinning: certificate not trusted for shapes.approov.io"))
        assertEquals("The connection failed Approov's pinning check", o.title)
        assertEquals("Shapes GET /v3/shapes not-sent - -", o.logLine("/v3/shapes"))
    }

    @Test
    fun untrustedCertificateWithoutApproovIsNoResponse() {
        val o = failure(NSURLErrorDomain!!, NSURLErrorServerCertificateUntrusted,
            mapOf(NSLocalizedDescriptionKey to "The certificate for this server is invalid."))
        assertEquals("No response", o.pill)
        assertEquals("The certificate for this server is invalid.", o.body)
    }

    @Test
    fun noResponseShowsThePlatformMessage() {
        val o = failure(NSURLErrorDomain!!, NSURLErrorCannotConnectToHost,
            mapOf(NSLocalizedDescriptionKey to "Could not connect to the server."))
        assertEquals("Couldn't reach the server", o.title)
        assertEquals("Could not connect to the server.", o.body)
    }
}
