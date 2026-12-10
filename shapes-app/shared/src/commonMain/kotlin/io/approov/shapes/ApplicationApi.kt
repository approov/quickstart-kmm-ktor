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

import io.ktor.client.*
import io.ktor.client.plugins.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.coroutines.*

internal expect val ApplicationDispatcher: CoroutineDispatcher

interface CustomHttpClient {
    fun getClient(): HttpClient
}
internal expect val ApplicationHttpClient: CustomHttpClient

class ApplicationApi : ShapesApi {
    private val HELLO_URL = "https://shapes.approov.io/hello"

    //*** COMMENT THE LINE BELOW TO USE APPROOV API PROTECTION
    private val SHAPES_URL = "https://shapes.approov.io/v1/shapes/"

    //*** UNCOMMENT THE LINE BELOW TO USE APPROOV API PROTECTION
    //private val SHAPES_URL = "https://shapes.approov.io/v3/shapes/"

    //*** UNCOMMENT THE LINE BELOW TO USE APPROOV API PROTECTION WITH INSTALLATION MESSAGE SIGNING
    //private val SHAPES_URL = "https://shapes.approov.io/v5/shapes/"

    //*** COMMENT THE LINE BELOW FOR APPROOV USING SECRETS PROTECTION
    private val SHAPES_API_KEY = "yXClypapWNHIifHUWmBIyPFAm"

    //*** UNCOMMENT THE LINE BELOW FOR APPROOV USING SECRETS PROTECTION
    //private val SHAPES_API_KEY = "shapes_api_key_placeholder"

    private val client by lazy { ApplicationHttpClient.getClient() }

    override val helloPath: String get() = Outcome.pathOf(HELLO_URL)
    override val shapesPath: String get() = Outcome.pathOf(SHAPES_URL)

    override suspend fun hello(): ShapesResponse = get(HELLO_URL)

    override suspend fun shape(): ShapesResponse = get(SHAPES_URL)

    // Sends the API key and the quickstart header, and reads the body whatever the status
    private suspend fun get(url: String): ShapesResponse {
        val response: HttpResponse = withTimeouts(client).get {
            url(url)
            headers {
                set("Api-Key", SHAPES_API_KEY)
                set("X-Approov-Quickstart", QUICKSTART_ID)
            }
        }
        return ShapesResponse(response.status.value, response.bodyAsText(), response.headers["X-Request-ID"])
    }
}

/**
 * Returns [client] with 15 second connect and socket timeouts. Without them OkHttp gives up after 10 seconds.
 * The client shares the engine of [client], so the Approov client still adds the token and pins the connection.
 * ShapesRequest times the whole request.
 */
internal fun withTimeouts(client: HttpClient): HttpClient = client.config {
    install(HttpTimeout) {
        connectTimeoutMillis = Outcome.TIMEOUT_SECONDS * 1000
        socketTimeoutMillis = Outcome.TIMEOUT_SECONDS * 1000
    }
}
