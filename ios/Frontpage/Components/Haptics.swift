import UIKit

/// One place for the app's haptic vocabulary, Alien Blue-style:
/// light taps for navigation-ish gestures, rigid thumps for votes,
/// notifications for outcomes.
enum Haptics {
    /// Collapse/expand, segment switches, small toggles.
    static func tap() {
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
    }

    /// Votes landing.
    static func thump() {
        UIImpactFeedbackGenerator(style: .rigid).impactOccurred()
    }

    /// Saves, subscribes — softer than a vote.
    static func soft() {
        UIImpactFeedbackGenerator(style: .soft).impactOccurred()
    }

    /// Reply posted, signed in.
    static func success() {
        UINotificationFeedbackGenerator().notificationOccurred(.success)
    }

    /// Action failed.
    static func error() {
        UINotificationFeedbackGenerator().notificationOccurred(.error)
    }
}
