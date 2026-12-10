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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProtectionTest {
    @Test
    fun v1IsApiKeyOnly() {
        val p = Protection.of("/v1/shapes", null)
        assertTrue(p.apiKey)
        assertFalse(p.approov)
        assertEquals("API key only. Anyone who copies the key can call the API.", p.sentence)
        assertEquals("Protection: API key on, Approov off, Signature off", p.accessibilityLabel)
    }

    @Test
    fun v3AddsApproov() {
        val p = Protection.of("/v3/shapes", "valid")
        assertTrue(p.approov)
        assertFalse(p.signature)
        assertEquals("Only the genuine app on a safe device gets a shape.", p.sentence)
    }

    @Test
    fun v5DependsOnTheLastShapeResponse() {
        assertEquals("The API also checks request signatures when message signing is on.", Protection.of("/v5/shapes", null).sentence)
        val signed = Protection.of("/v5/shapes", "valid")
        assertTrue(signed.signature)
        assertEquals("Each request is also signed by this app install.", signed.sentence)
        assertEquals("Protection: API key on, Approov on, Signature on", signed.accessibilityLabel)
        val off = Protection.of("/v5/shapes", "not_required")
        assertFalse(off.signature)
        assertEquals("Message signing is off for this app, so its requests are not signed.", off.sentence)
    }

    @Test
    fun otherPathHidesTheMeter() {
        val p = Protection.of("/v2/shapes", null)
        assertFalse(p.isKnown)
        assertNull(p.sentence)
    }
}
