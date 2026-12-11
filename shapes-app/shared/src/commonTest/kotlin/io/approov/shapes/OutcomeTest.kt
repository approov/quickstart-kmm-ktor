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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OutcomeTest {
    private val id = "6e91b433-a320-444d-99fb-31a61410ed39"

    private fun response(hello: Boolean, status: Int, body: String?, requestId: String? = null) =
        Outcome.fromResponse(hello, ShapesResponse(status, body, requestId))

    @Test
    fun pathWithoutTrailingSlash() {
        assertEquals("/v3/shapes", Outcome.pathOf("https://shapes.approov.io/v3/shapes/"))
        assertEquals("/v3/shapes", Outcome.pathOf("https://shapes.approov.io/v3/shapes"))
        assertEquals("/hello", Outcome.pathOf("https://shapes.approov.io/hello"))
    }

    @Test
    fun helloIsConnected() {
        val o = response(true, 200, "Hello, World!", id)
        assertEquals(Graphic.HELLO, o.graphic)
        assertEquals("200", o.pill)
        assertEquals("Connected", o.title)
        assertEquals("The app reached shapes.approov.io.", o.body)
        assertEquals(id, o.requestId)
        assertEquals("Shapes GET /hello 200 - $id", o.logLine("/hello"))
    }

    @Test
    fun shapeShowsNameAndStatus() {
        val o = response(false, 200,
            """{"shape":"Circle","status":"Circle (approoved and api key valid)","message_signature":{"install":"valid"}}""", id)
        assertEquals(Graphic.CIRCLE, o.graphic)
        assertEquals(Tone.OK, o.tone)
        assertEquals("Circle", o.title)
        assertEquals("Circle (approoved and api key valid)", o.body)
        assertEquals("valid", o.installSignature)
        assertEquals("Shapes GET /v5/shapes 200 - $id", o.logLine("/v5/shapes"))
    }

    @Test
    fun shapeNameIsCapitalised() {
        val o = response(false, 200, """{"shape":"triangle","status":"triangle"}""")
        assertEquals(Graphic.TRIANGLE, o.graphic)
        assertEquals("Triangle", o.title)
    }

    @Test
    fun unknownShapeShowsValueAsSent() {
        val o = response(false, 200, """{"shape":"Hexagon","status":"Hexagon"}""")
        assertEquals(Graphic.IDLE, o.graphic)
        assertEquals("Hexagon", o.title)
        assertEquals("Unknown shape", o.body)
    }

    @Test
    fun rejectionUsesErrorObject() {
        val body = """{"status":"missing approov token","error":{"stage":"approov_token","code":"token_missing",""" +
            """"reason":"the request has no Approov-Token header","hint":"Add the token.","request_id":"$id"}}"""
        val o = response(false, 400, body, "other")
        assertEquals(Graphic.REJECTED, o.graphic)
        assertEquals(Tone.ERROR, o.tone)
        assertEquals("400", o.pill)
        assertEquals("token_missing", o.code)
        assertEquals("The request has no Approov-Token header", o.title)
        assertEquals("Add the token.", o.hint)
        assertEquals(id, o.requestId)
        assertEquals("Shapes GET /v3/shapes 400 token_missing $id", o.logLine("/v3/shapes"))
    }

    @Test
    fun requestIdFallsBackToHeader() {
        val o = response(false, 401, """{"error":{"code":"api_key_invalid","reason":"wrong key"}}""", id)
        assertEquals(id, o.requestId)
        assertEquals("Wrong key", o.title)
    }

    @Test
    fun rejectionWithoutErrorUsesStatus() {
        val o = response(false, 400, """{"status":"invalid api key"}""", id)
        assertEquals("invalid api key", o.title)
        assertNull(o.code)
        assertEquals(id, o.requestId)
        assertEquals("Check that the URL is https://shapes.approov.io and nothing between the app and the API blocks the request.", o.hint)
    }

    @Test
    fun rejectionThatIsNotJson() {
        val o = response(false, 404, "Not Found")
        assertEquals("Request rejected", o.title)
        assertEquals("Shapes GET /v9/shapes 404 - -", o.logLine("/v9/shapes"))
    }

    @Test
    fun serverError() {
        val o = response(false, 502, "<html>", id)
        assertEquals(Graphic.REJECTED, o.graphic)
        assertEquals("The server failed", o.title)
        assertEquals("Try again. If it keeps failing, send the request ID to Approov support.", o.hint)
    }

    @Test
    fun connectTimeoutIsTimeout() {
        val o = Outcome.fromFailure(ConnectTimeoutException("connect timeout"))
        assertEquals(Graphic.OFFLINE, o.graphic)
        assertEquals("No response", o.pill)
        assertEquals("Couldn't reach the server", o.title)
        assertEquals("The request timed out after 15 seconds.", o.body)
        assertEquals("Shapes GET /v1/shapes no-response - -", o.logLine("/v1/shapes"))
    }
}
