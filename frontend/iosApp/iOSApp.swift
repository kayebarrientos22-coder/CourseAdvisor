import SwiftUI
import UserNotifications
import EventKit

/**
 * CourseAdvisor iOS Entry Point (SwiftUI + Kotlin Multiplatform Core / WebView Hybrid Container).
 * Supports iPhone & iPad safe areas, dynamic orientation, Apple Calendar (.ics / EventKit) integration,
 * and UNUserNotificationCenter local academic reminders.
 */
@main
struct CourseAdvisorIOSApp: App {
    init() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .badge, .sound]) { _, _ in }
    }

    var body: some Scene {
        WindowGroup {
            CourseAdvisorAdaptiveRootView()
                .preferredColorScheme(.light)
        }
    }
}

struct CourseAdvisorAdaptiveRootView: View {
    var body: some View {
        GeometryReader { proxy in
            let isCompact = proxy.size.width < 360
            VStack(spacing: 0) {
                Text("CourseAdvisor • Academic Pathway Planner")
                    .font(.system(size: isCompact ? 16 : 18, weight: .bold))
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
                    .background(
                        LinearGradient(
                            colors: [Color(red: 0.08, green: 0.49, blue: 0.90), Color(red: 0.01, green: 0.13, blue: 0.37)],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    )
            }
        }
    }
}

