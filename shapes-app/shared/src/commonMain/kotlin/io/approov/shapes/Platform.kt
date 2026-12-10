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

// What each platform does differently: the quickstart ID, the log, and how its errors look

// Tells the Shapes API which quickstart sent the request: quickstart-kmm-ktor/android or quickstart-kmm-ktor/ios
internal expect val QUICKSTART_ID: String

/** Writes one log line, for example "Shapes GET /v3/shapes 400 token_missing 6e91b433-...". */
internal expect fun logShapes(line: String)

/** The outcome for an Approov error or a failed pinning check, or null for any other error. */
internal expect fun platformFailure(e: Throwable): Outcome?

/** The platform's own message for an error, for the "No response" card. */
internal expect fun platformMessage(e: Throwable): String
