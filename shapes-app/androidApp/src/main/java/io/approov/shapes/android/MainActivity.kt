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

import androidx.appcompat.app.AppCompatActivity
import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Button
import android.widget.ImageView
import io.approov.shapes.Graphic
import io.approov.shapes.Outcome
import io.approov.shapes.ShapesRequest

// *** UNCOMMENT THE LINE BELOW FOR APPROOV ***
//import io.approov.service.okhttp.ApproovService

class MainActivity: AppCompatActivity(), ShapesRequest.Receiver {
    private val requests = ShapesRequest.shared
    private lateinit var activity: Activity
    private lateinit var statusView: View
    private lateinit var statusImageView: ImageView
    private lateinit var statusTextView: TextView
    private lateinit var helloCheckButton: Button
    private lateinit var shapesCheckButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        activity = this

        // *** UNCOMMENT THE LINE BELOW FOR APPROOV ***
        //ApproovService.initialize(getApplicationContext(), "<enter-your-config-string-here>")

        // *** UNCOMMENT THE LINE BELOW FOR APPROOV USING SECRETS PROTECTION ***
        //ApproovService.addSubstitutionHeader("Api-Key", null)

        // find controls
        statusView = findViewById(R.id.viewStatus)
        statusImageView = findViewById<View>(R.id.imgStatus) as ImageView
        statusTextView = findViewById(R.id.txtStatus)
        helloCheckButton = findViewById(R.id.btnConnectionCheck)
        shapesCheckButton = findViewById(R.id.btnShapesCheck)

        // the one request in flight, kept outside the activity; while it runs, taps on both buttons are ignored
        helloCheckButton.setOnClickListener { requests.sayHello() }
        shapesCheckButton.setOnClickListener { requests.getShape() }
        requests.attach(this)
    }

    override fun showLoading(hello: Boolean, path: String) {
        statusView.visibility = View.INVISIBLE
    }

    override fun showResult(path: String, outcome: Outcome, animate: Boolean) {
        statusImageView.setImageResource(when (outcome.graphic) {
            Graphic.HELLO -> R.drawable.hello
            Graphic.CIRCLE -> R.drawable.circle
            Graphic.SQUARE -> R.drawable.square
            Graphic.RECTANGLE -> R.drawable.rectangle
            Graphic.TRIANGLE -> R.drawable.triangle
            else -> R.drawable.confused
        })
        statusTextView.text = outcome.title
        statusView.visibility = View.VISIBLE
    }

    override fun onDestroy() {
        requests.detach(this)
        super.onDestroy()
    }

}
