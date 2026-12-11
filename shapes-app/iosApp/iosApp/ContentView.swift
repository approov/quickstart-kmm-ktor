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

import UIKit
import shared

// *** STEP 4: UNCOMMENT THE LINES BELOW TO ADD APPROOV ***
//import ApproovNSURLSessionObjC
//import ApproovNSURLSession

class ViewController: UIViewController {
    // the one request in flight, shared with the Kotlin code; while it runs, taps on both buttons are ignored
    private let requests = ShapesRequest.companion.shared

    override func viewDidLoad() {
        super.viewDidLoad()

        // *** STEP 4: UNCOMMENT THE LINE BELOW AND ADD YOUR CONFIG STRING ***
        //ApproovService.initialize("<enter-your-config-string-here>", error: nil)

        // *** STEP 5: UNCOMMENT THE LINE BELOW AND ADD YOUR DEV KEY ***
        #if DEBUG
        //ApproovService.setDevKey("<enter-your-dev-key-here>")
        #endif

        // *** STEP 6: UNCOMMENT THE LINES BELOW TO SEND REQUESTS THROUGH APPROOV ***
        //let delegate = IOSHttpClient.companion.getDelegate()
        //let session = ApproovNSURLSession(configuration: .default, delegate: delegate, delegateQueue: OperationQueue.current)
        //IOSHttpClient.companion.setSession(pNSURLSession: session!)

        // *** STEP 8: UNCOMMENT THE LINES BELOW TO SIGN EACH REQUEST ***
        //ApproovService.setServiceMutator(
        //    ApproovDefaultMessageSigning().setDefaultFactory(
        //        ApproovDefaultMessageSigning.generateDefaultSignatureParametersFactory()))

        // *** STEP 9: UNCOMMENT THE LINE BELOW TO PROTECT THE API KEY ***
        //ApproovService.addSubstitutionHeader("Api-Key", requiredPrefix: nil)

        // Set up the screen (see ShapesView.swift)
        shapesView.configure(subtitle: "Kotlin Multiplatform · Ktor")
        shapesView.helloButton.addTarget(self, action: #selector(checkHello), for: .touchUpInside)
        shapesView.shapeButton.addTarget(self, action: #selector(checkShape), for: .touchUpInside)
        showProtection()
        requests.attach(r: self)
    }

    // The screen, from Main.storyboard
    var shapesView: ShapesView { return view as! ShapesView }

    @objc func checkHello() {
        requests.sayHello()
    }

    @objc func checkShape() {
        requests.getShape()
    }

    // The protection meter follows the path of SHAPES_URL in the shared ApplicationApi.kt
    private func showProtection() {
        shapesView.showProtection(path: requests.shapesPath, protection: requests.protection)
    }
}

extension ViewController: ShapesRequestReceiver {
    func showLoading(hello: Bool, path: String) {
        shapesView.showLoading(path: path, from: hello ? shapesView.helloButton : shapesView.shapeButton)
    }

    func showResult(path: String, outcome: Outcome, animate: Bool) {
        shapesView.show(ShapesResult(outcome), animate: animate)
        showProtection()
    }
}
