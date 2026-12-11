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

package io.approov.shapes.android

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import io.approov.shapes.Outcome
import io.approov.shapes.ShapesRequest

// *** STEP 4: UNCOMMENT THE LINE BELOW TO ADD APPROOV ***
//import io.approov.service.okhttp.ApproovService

// *** STEP 8: UNCOMMENT THE LINE BELOW TO SIGN EACH REQUEST ***
//import io.approov.service.okhttp.ApproovDefaultMessageSigning

class MainActivity: Activity(), ShapesRequest.Receiver {
    private lateinit var screen: ShapesScreen

    // the one request in flight, kept outside the activity; while it runs, taps on both buttons are ignored
    private val requests = ShapesRequest.shared

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // *** STEP 4: UNCOMMENT THE LINE BELOW AND ADD YOUR CONFIG STRING ***
        //ApproovService.initialize(getApplicationContext(), "<enter-your-config-string-here>")

        // *** STEP 5: UNCOMMENT THE LINES BELOW AND ADD YOUR DEV KEY ***
        //if (BuildConfig.DEBUG) {
        //    ApproovService.setDevKey("<enter-your-dev-key-here>")
        //}

        // *** STEP 8: UNCOMMENT THE LINES BELOW TO SIGN EACH REQUEST ***
        //ApproovService.setServiceMutator(
        //    ApproovDefaultMessageSigning().setDefaultFactory(
        //        ApproovDefaultMessageSigning.generateDefaultSignatureParametersFactory()
        //    )
        //)

        // *** STEP 9: UNCOMMENT THE LINE BELOW TO PROTECT THE API KEY ***
        //ApproovService.addSubstitutionHeader("Api-Key", null)

        // phones are portrait only; tablets turn freely
        if (resources.configuration.smallestScreenWidthDp < 600) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        setContentView(R.layout.activity_main)
        screen = ShapesScreen(this, onHello = { requests.sayHello() }, onShape = { requests.getShape() })
        showProtection()

        // shows the last result, and the request in flight, after a rotation or a switch to dark mode
        requests.attach(this)
    }

    override fun showLoading(hello: Boolean, path: String) {
        screen.showLoading(hello, path)
    }

    override fun showResult(path: String, outcome: Outcome, animate: Boolean) {
        screen.showOutcome(outcome, animate)
        showProtection()
    }

    override fun onDestroy() {
        requests.detach(this)
        super.onDestroy()
    }

    // The protection meter follows the path of SHAPES_URL in the shared ApplicationApi.kt
    private fun showProtection() {
        screen.showProtection(requests.shapesPath, requests.protection)
    }
}
