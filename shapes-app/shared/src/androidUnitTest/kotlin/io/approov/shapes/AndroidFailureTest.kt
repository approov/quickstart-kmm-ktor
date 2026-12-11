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

import io.approov.service.okhttp.ApproovException
import io.approov.service.okhttp.ApproovNetworkException
import io.approov.service.okhttp.ApproovRejectionException
import java.io.IOException
import java.net.UnknownHostException
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.test.Test
import kotlin.test.assertEquals

class AndroidFailureTest {
    @Test
    fun noResponseShowsThePlatformMessage() {
        val o = Outcome.fromFailure(UnknownHostException("Unable to resolve host \"shapes.approov.io\""))
        assertEquals(Graphic.OFFLINE, o.graphic)
        assertEquals(Tone.NETWORK, o.tone)
        assertEquals("No response", o.pill)
        assertEquals("Unable to resolve host \"shapes.approov.io\"", o.body)
    }

    @Test
    fun pinning() {
        val o = Outcome.fromFailure(SSLPeerUnverifiedException("Certificate pinning failure"))
        assertEquals("Not sent", o.pill)
        assertEquals("The connection failed Approov's pinning check", o.title)
        assertEquals("Certificate pinning failure", o.body)
        assertEquals("Shapes GET /v3/shapes not-sent - -", o.logLine("/v3/shapes"))
    }

    @Test
    fun approovRejection() {
        val o = Outcome.fromFailure(IOException("wrapped", ApproovRejectionException("rejected", "ABCDEFGHIJ", "rooted")))
        assertEquals(Graphic.REJECTED, o.graphic)
        assertEquals("Not sent", o.pill)
        assertEquals("The device failed Approov's checks", o.title)
        assertEquals("rejected", o.body)
        assertEquals("ARC: ABCDEFGHIJ. Rejection reasons: rooted. Send the ARC to Approov support to find out why.", o.hint)
    }

    @Test
    fun approovRejectionWithoutReasons() {
        val o = Outcome.fromFailure(ApproovRejectionException("rejected", "ABCDEFGHIJ", null))
        assertEquals("ARC: ABCDEFGHIJ. Send the ARC to Approov support to find out why.", o.hint)
    }

    @Test
    fun approovNetwork() {
        val o = Outcome.fromFailure(ApproovNetworkException("no network"))
        assertEquals(Graphic.OFFLINE, o.graphic)
        assertEquals(Tone.NETWORK, o.tone)
        assertEquals("Approov couldn't reach its service", o.title)
        assertEquals("Check that the device is online, then try again.", o.hint)
    }

    @Test
    fun approovOther() {
        val o = Outcome.fromFailure(ApproovException("not initialized"))
        assertEquals("Approov isn't set up correctly", o.title)
        assertEquals("not initialized", o.body)
    }

    @Test
    fun plainIOExceptionIsNoResponse() {
        assertEquals("No response", Outcome.fromFailure(IOException("closed")).pill)
    }
}
