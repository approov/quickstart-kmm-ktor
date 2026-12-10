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

import SwiftUI
import shared

import UIKit

//*** UNCOMMENT THE LINE BELOW TO USE APPROOV
//import approov_service_nsurlsession

class ViewController: UIViewController {
    @IBOutlet weak var statusImageView: UIImageView!
    @IBOutlet weak var statusTextView: UILabel!

    override func viewDidLoad() {
        super.viewDidLoad()

        //*** UNCOMMENT THE LINES BELOW TO USE APPROOV
        /*ApproovService.initialize("<enter-your-config-string-here>", error: nil)
        let delegate = IOSHttpClient.companion.getDelegate()
        let session = ApproovNSURLSession.init(configuration: .default, delegate: delegate, delegateQueue: OperationQueue.current)
        IOSHttpClient.companion.setSession(pNSURLSession: session!)*/
        
        //*** UNCOMMENT THE LINE BELOW FOR APPROOV USING SECRETS PROTECTION
        //ApproovService.addSubstitutionHeader("Api-Key", requiredPrefix: nil)
    }

    // the one request in flight; while it runs, taps on both buttons are ignored
    private let requests = ShapesRequest.companion.shared

    @IBAction func checkHello() {
        requests.sayHello()
    }

    @IBAction func checkShape() {
        requests.getShape()
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        requests.attach(r: self)
    }
}

extension ViewController: ShapesRequestReceiver {
    func showLoading(hello: Bool, path: String) {
        statusTextView.text = "Calling \(path)…"
        statusImageView.image = UIImage(named: "approov")
    }

    func showResult(path: String, outcome: Outcome, animate: Bool) {
        statusTextView.text = outcome.title
        switch outcome.graphic {
        case .hello: statusImageView.image = UIImage(named: "hello")
        case .circle: statusImageView.image = UIImage(named: "Circle")
        case .square: statusImageView.image = UIImage(named: "Square")
        case .rectangle: statusImageView.image = UIImage(named: "Rectangle")
        case .triangle: statusImageView.image = UIImage(named: "Triangle")
        default: statusImageView.image = UIImage(named: "confused")
        }
    }
}
