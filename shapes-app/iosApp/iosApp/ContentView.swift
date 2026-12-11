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

//*** UNCOMMENT THE LINE BELOW TO USE APPROOV
//import approov_service_nsurlsession

class ViewController: UIViewController {
    // the one request in flight, shared with the Kotlin code; while it runs, taps on both buttons are ignored
    private let requests = ShapesRequest.companion.shared

    override func viewDidLoad() {
        super.viewDidLoad()

        //*** UNCOMMENT THE LINES BELOW TO USE APPROOV
        /*ApproovService.initialize("<enter-your-config-string-here>", error: nil)
        let delegate = IOSHttpClient.companion.getDelegate()
        let session = ApproovNSURLSession.init(configuration: .default, delegate: delegate, delegateQueue: OperationQueue.current)
        IOSHttpClient.companion.setSession(pNSURLSession: session!)*/
        
        //*** UNCOMMENT THE LINE BELOW FOR APPROOV USING SECRETS PROTECTION
        //ApproovService.addSubstitutionHeader("Api-Key", requiredPrefix: nil)

        //*** UNCOMMENT THE LINES BELOW FOR APPROOV USING INSTALLATION MESSAGE SIGNING
        //ApproovService.setServiceMutator(
        //    ApproovDefaultMessageSigning().setDefaultFactory(
        //        ApproovDefaultMessageSigning.generateDefaultSignatureParametersFactory()))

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
