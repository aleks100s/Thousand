import ComposeApp
import FirebaseAnalytics
import SwiftUI

@main
struct iOSApp: App {
    private let observer = DefaultShakeDeviceObserver()
    private let gamePresenceObserver = IOSGamePresenceObserver()
    private let accountService: IOSAccountService
    private let multiplayerRepository: IOSMultiplayerRepository
    
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate
    
    init() {
        let accountService = IOSAccountService()
        self.accountService = accountService
        self.multiplayerRepository = IOSMultiplayerRepository()
        KoinKt.doInitKoin(
            shakeDeviceObserver: observer,
            gamePresenceObserver: gamePresenceObserver,
            nativeAccountService: accountService,
            multiplayerRepository: multiplayerRepository,
            logAnalyticsEvent: { name, parameters in
                Analytics.logEvent(name, parameters: parameters)
            }
        )
    }

    var body: some Scene {
        WindowGroup {
            ContentView(observer: observer)
                .onOpenURL { url in
                    MainViewControllerKt.openLobbyInvitation(url: url.absoluteString)
                }
        }
    }
}
