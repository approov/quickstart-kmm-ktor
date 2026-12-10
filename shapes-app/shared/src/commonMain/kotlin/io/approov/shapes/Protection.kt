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

/**
 * The checks a request to the shapes URL faces or passed. The level comes from the URL path, so changing SHAPES_URL
 * in ApplicationApi.kt, as the tutorial does, updates the meter. [sentence] is null for a path that is not v1, v3 or v5.
 */
data class Protection(val apiKey: Boolean, val approov: Boolean, val signature: Boolean, val sentence: String?) {
    val isKnown: Boolean get() = sentence != null

    /** The one label screen readers hear, for example "Protection: API key on, Approov on, Signature off". */
    val accessibilityLabel: String
        get() = "Protection: API key ${onOff(apiKey)}, Approov ${onOff(approov)}, Signature ${onOff(signature)}"

    companion object {
        /**
         * The level for [path] (without a trailing slash). [installSignature] is message_signature.install from the
         * last shape response: v5 shows a signature only after the API said it checked a valid one.
         */
        fun of(path: String, installSignature: String?): Protection = when (path) {
            "/v1/shapes" -> Protection(true, false, false, "API key only. Anyone who copies the key can call the API.")
            "/v3/shapes" -> Protection(true, true, false, "Only the genuine app on a safe device gets a shape.")
            "/v5/shapes" -> when (installSignature) {
                "valid" -> Protection(true, true, true, "Each request is also signed by this app install.")
                "not_required" -> Protection(true, true, false, "Message signing is off for this app, so its requests are not signed.")
                else -> Protection(true, true, false, "The API also checks request signatures when message signing is on.")
            }
            else -> Protection(false, false, false, null)
        }

        private fun onOff(on: Boolean) = if (on) "on" else "off"
    }
}
