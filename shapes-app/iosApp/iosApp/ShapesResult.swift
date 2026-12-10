// MIT License
//
// Copyright (c) 2016-present, Approov Ltd.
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

// What the screen shows for one request, made from the shared Outcome (see Outcome.kt in the shared module).

import Foundation
import shared

// The four shapes the API returns
enum ShapeKind: String, CaseIterable {
    case circle, square, triangle, rectangle

    var name: String { rawValue.prefix(1).uppercased() + rawValue.dropFirst() }
}

// The graphic in the middle of the screen
enum StageGraphic: Equatable {
    case idle               // dashed outline, before the first request and while loading
    case hello              // tick
    case rejected           // dashed outline and a cross
    case noResponse         // dashed outline and "!"
    case shape(ShapeKind)   // the shape in its colour
    case unknownShape       // dashed outline, for a shape the app does not know

    var accessibilityLabel: String {
        switch self {
        case .idle: return "No shape yet"
        case .hello: return "Connected"
        case .rejected: return "Request rejected"
        case .noResponse: return "No response"
        case .shape(let kind): return kind.name
        case .unknownShape: return "Unknown shape"
        }
    }
}

// The colour of the status pill
enum ResultTone {
    case ok, error, network
}

struct ShapesResult {
    var stage: StageGraphic
    var pill: String                // HTTP status, "Not sent" or "No response"
    var tone: ResultTone
    var code: String?               // error.code from the API
    var title: String
    var body: String?
    var hint: String?               // shown under "What to check"
    var requestID: String?

    init(_ outcome: Outcome) {
        switch outcome.graphic {
        case .hello: stage = .hello
        case .circle: stage = .shape(.circle)
        case .square: stage = .shape(.square)
        case .triangle: stage = .shape(.triangle)
        case .rectangle: stage = .shape(.rectangle)
        case .rejected: stage = .rejected
        case .offline: stage = .noResponse
        default: stage = outcome.isShape ? .unknownShape : .idle
        }
        switch outcome.tone {
        case .ok: tone = .ok
        case .network: tone = .network
        default: tone = .error
        }
        pill = outcome.pill
        code = outcome.code
        title = outcome.title
        body = outcome.body
        hint = outcome.hint
        requestID = outcome.requestId
    }
}
