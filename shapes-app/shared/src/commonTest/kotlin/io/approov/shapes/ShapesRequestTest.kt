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

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShapesRequestTest {
    // A Shapes API whose answers the test hands out one at a time
    private class FakeApi(override val shapesPath: String = "/v5/shapes") : ShapesApi {
        override val helloPath = "/hello"
        var calls = 0
        var next = CompletableDeferred<ShapesResponse>()
        var hang = false
        override suspend fun hello(): ShapesResponse = answer()
        override suspend fun shape(): ShapesResponse = answer()
        private suspend fun answer(): ShapesResponse {
            calls++
            if (hang) awaitCancellation()
            return next.await().also { next = CompletableDeferred() }
        }
    }

    private class Screen : ShapesRequest.Receiver {
        val events = mutableListOf<String>()
        var outcome: Outcome? = null
        override fun showLoading(hello: Boolean, path: String) { events += "loading $path" }
        override fun showResult(path: String, outcome: Outcome, animate: Boolean) {
            events += "result $path ${outcome.logStatus} animate=$animate"
            this.outcome = outcome
        }
    }

    private val scope = TestScope()
    private val api = FakeApi()
    private val lines = mutableListOf<String>()
    private val request = ShapesRequest(scope, api = { api }, log = { lines += it })

    private val signedShape = ShapesResponse(200,
        """{"shape":"Square","status":"ok","message_signature":{"install":"valid"}}""", "id-1")

    @Test
    fun oneRequestAtATime() {
        val screen = Screen()
        request.attach(screen)
        assertTrue(request.getShape())
        assertFalse(request.sayHello())
        assertFalse(request.getShape())
        scope.runCurrent()
        assertEquals(1, api.calls)
        assertTrue(request.busy)

        api.next.complete(signedShape)
        scope.runCurrent()
        assertFalse(request.busy)
        assertEquals(listOf("loading /v5/shapes", "result /v5/shapes 200 animate=true"), screen.events)
        assertEquals(listOf("Shapes GET /v5/shapes 200 - id-1"), lines)
        assertTrue(request.sayHello())
    }

    @Test
    fun timesOutAfter15Seconds() {
        val screen = Screen()
        request.attach(screen)
        api.hang = true
        request.getShape()
        scope.advanceTimeBy(14_999)
        scope.runCurrent()
        assertNull(screen.outcome)
        assertTrue(request.busy)

        scope.advanceTimeBy(2)
        scope.runCurrent()
        assertEquals("The request timed out after 15 seconds.", screen.outcome?.body)
        assertEquals("No response", screen.outcome?.pill)
        assertEquals(listOf("Shapes GET /v5/shapes no-response - -"), lines)
        assertFalse(request.busy)
    }

    @Test
    fun keepsTheResultWhenTheScreenIsRecreated() {
        val first = Screen()
        request.attach(first)
        request.getShape()
        scope.runCurrent()
        // the screen goes away mid-request, for example on a dark mode switch
        request.detach(first)
        val second = Screen()
        request.attach(second)
        assertEquals(listOf("loading /v5/shapes"), second.events)
        assertFalse(request.getShape())

        api.next.complete(signedShape)
        scope.runCurrent()
        assertEquals("Square", second.outcome?.title)
        assertEquals(1, first.events.size)

        // a third screen shows the last result straight away, without the animation
        val third = Screen()
        request.attach(third)
        assertEquals(listOf("result /v5/shapes 200 animate=false"), third.events)
    }

    @Test
    fun installSignatureComesFromShapeResponsesOnly() {
        request.attach(Screen())
        request.getShape()
        api.next.complete(signedShape)
        scope.runCurrent()
        assertEquals("valid", request.installSignature)
        assertTrue(request.protection.signature)

        // a rejection leaves the meter as it was
        request.getShape()
        api.next.complete(ShapesResponse(400, """{"error":{"code":"signature_missing","reason":"no signature"}}""", null))
        scope.runCurrent()
        assertEquals("valid", request.installSignature)

        // hello does not change it either
        request.sayHello()
        api.next.complete(ShapesResponse(200, "Hello", null))
        scope.runCurrent()
        assertEquals("valid", request.installSignature)
    }

    @Test
    fun failuresBecomeOutcomes() {
        val screen = Screen()
        request.attach(screen)
        request.getShape()
        api.next.completeExceptionally(IllegalStateException("socket closed"))
        scope.runCurrent()
        assertEquals("Couldn't reach the server", screen.outcome?.title)
        assertEquals(listOf("Shapes GET /v5/shapes no-response - -"), lines)
    }
}
