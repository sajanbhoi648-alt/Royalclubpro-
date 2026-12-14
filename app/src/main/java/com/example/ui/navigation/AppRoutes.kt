package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable
    data object SplashRoute : AppRoute

    @Serializable
    data object LoginRoute : AppRoute

    @Serializable
    data object SignupRoute : AppRoute

    @Serializable
    data object PhoneLoginRoute : AppRoute

    @Serializable
    data class OtpVerificationRoute(
        val contact: String,
        val flowType: String = "PHONE_LOGIN"
    ) : AppRoute

    @Serializable
    data object ForgotPasswordRoute : AppRoute

    @Serializable
    data class MpinRoute(
        val isSetupMode: Boolean = false
    ) : AppRoute

    @Serializable
    data object BiometricRoute : AppRoute

    @Serializable
    data object DashboardRoute : AppRoute

    @Serializable
    data object MyBidsRoute : AppRoute

    @Serializable
    data object BidHistoryRoute : AppRoute

    @Serializable
    data object PassbookRoute : AppRoute

    @Serializable
    data object AddFundsRoute : AppRoute

    @Serializable
    data object AddFundDetailRoute : AppRoute

    @Serializable
    data object WithdrawalRoute : AppRoute

    @Serializable
    data object BankDetailsRoute : AppRoute

    @Serializable
    data object UpiDetailsRoute : AppRoute

    @Serializable
    data object DepositHistoryRoute : AppRoute

    @Serializable
    data object WithdrawHistoryRoute : AppRoute

    @Serializable
    data object GameTimingRoute : AppRoute

    @Serializable
    data object GameRatesRoute : AppRoute

    @Serializable
    data object ProfileRoute : AppRoute

    @Serializable
    data object SettingsRoute : AppRoute

    @Serializable
    data object ChangeMpinRoute : AppRoute

    @Serializable
    data object HowToPlayRoute : AppRoute

    @Serializable
    data object UserIdeaRoute : AppRoute

    @Serializable
    data object GamesRatesRoute : AppRoute

    @Serializable
    data object NotificationsRoute : AppRoute

    @Serializable
    data object SupportRoute : AppRoute

    @Serializable
    data object FaqRoute : AppRoute

    @Serializable
    data object PrivacyPolicyRoute : AppRoute

    @Serializable
    data object TermsRoute : AppRoute

    @Serializable
    data object AdminLoginRoute : AppRoute

    @Serializable
    data object AdminPanelRoute : AppRoute

    @Serializable
    data object AnnouncementsRoute : AppRoute

    @Serializable
    data object AiAssistantRoute : AppRoute

    @Serializable
    data object MarketResultsRoute : AppRoute

    @Serializable
    data class MarketChartsRoute(
        val marketId: String,
        val initialTab: Int = 0
    ) : AppRoute

    @Serializable
    data class MarketPlayRoute(
        val marketId: String,
        val screenId: Int = 20
    ) : AppRoute

    @Serializable
    data class ModeDetailRoute(
        val marketId: String,
        val modeIndex: Int,
        val screenId: Int = 21
    ) : AppRoute
}
