import XCTest

/// The one thing a screenshot cannot prove: that tapping a row pushes the detail
/// screen and that going back returns to the list.
///
/// This drives the app through the simulator's accessibility tree rather than
/// calling the model directly, so it exercises the parts the Kotlin code does
/// not own -- navigation, and the SwiftUI state that feeds it.
final class RepoBrowserUITests: XCTestCase {

    override func setUp() {
        continueAfterFailure = false
    }

    func testTappingARowOpensTheDetailAndBackReturns() {
        let app = XCUIApplication()
        app.launch()

        // Rows come from the network, so allow time for the first load. No
        // `sleep`: waitForExistence polls.
        let firstRow = app.cells.firstMatch
        XCTAssertTrue(
            firstRow.waitForExistence(timeout: 60),
            "the list never appeared; hierarchy:\n\(app.debugDescription)"
        )

        firstRow.tap()

        // Matched by substring: SwiftUI reads a plain string literal as markdown,
        // so the backticks around `owner` and `name` are styling and do not
        // appear in the accessibility label.
        let detailBody = app.staticTexts
            .matching(NSPredicate(format: "label CONTAINS %@", "typed navigation value"))
            .firstMatch
        XCTAssertTrue(
            detailBody.waitForExistence(timeout: 10),
            "tapping a row did not open the detail screen; hierarchy:\n\(app.debugDescription)"
        )

        app.navigationBars.buttons.element(boundBy: 0).tap()

        XCTAssertTrue(
            app.cells.firstMatch.waitForExistence(timeout: 10),
            "going back did not return to the list"
        )
        XCTAssertFalse(detailBody.exists, "the detail screen is still on screen after going back")
    }
}
