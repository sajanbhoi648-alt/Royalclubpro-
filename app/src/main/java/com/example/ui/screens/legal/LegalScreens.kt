package com.example.ui.screens.legal

import com.example.ui.components.cinematicBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.RoyalCard
import com.example.ui.components.RoyalPrimaryButton
import com.example.ui.components.RoyalPageBadge
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.DarkPurple
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MainBackground
import com.example.ui.theme.MainText
import com.example.ui.theme.MontserratFontFamily
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PurpleInk
import com.example.ui.theme.SecondaryText
import com.example.ui.i18n.tr

@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit
) {
    val sections = listOf(
        "1. Information We Collect" to
            "ROYAL CLUB PRO collects only the membership details you actively provide—such as your full name, email address, mobile number, and optional profile photo selected via the Android Photo Picker—alongside device push tokens required to deliver security and club notifications.",
        "2. Biometric & MPIN Protection" to
            "Fingerprint authentication is processed strictly on-device through Android's native BiometricPrompt hardware enclave. ROYAL CLUB PRO never stores, transmits, or accesses raw fingerprint templates. Your 4-digit MPIN is transmitted only over encrypted TLS channels when backend authentication is active.",
        "3. Push Notifications (Firebase Cloud Messaging)" to
            "With your explicit runtime consent on Android 13 and above, ROYAL CLUB PRO registers an FCM device token to deliver general club announcements and account-security alerts. You may manage individual notification channels or revoke system notification access anytime in Account Settings.",
        "4. Data Retention & Zero-Sale Commitment" to
            "We never sell or rent member contact information to third parties. Account records are retained solely for active membership operations, security auditing, and concierge support fulfillment.",
        "5. Contact & Privacy Requests" to
            "To request profile corrections, export, or deletion of your ROYAL CLUB PRO account data, reach out through Customer Support or contact our Data Protection Desk."
    )

    LegalDocumentScreen(
        topBarTitle = "PRIVACY POLICY",
        documentTitle = "ROYAL CLUB PRO Privacy Policy",
        lastUpdated = "Last Updated: December 2026",
        sections = sections,
        onBack = onBack
    )
}

@Composable
fun TermsScreen(
    onBack: () -> Unit
) {
    val sections = listOf(
        "1. Membership Eligibility & Access" to
            "Access to ROYAL CLUB PRO is granted to registered club members for viewing club announcements, managing account credentials, receiving security notifications, and reaching concierge support.",
        "2. Account Credentials & MPIN Security" to
            "You are responsible for safeguarding your password, OTP verification codes, and 4-digit MPIN. Never share one-time passcodes with anyone—including individuals claiming to represent support.",
        "3. Acceptable Use" to
            "Members agree not to attempt unauthorized API access, automated scraping, reverse engineering, or disruption of notification and concierge services.",
        "4. Notifications & Service Updates" to
            "By enabling push alerts, you consent to receive service announcements and critical account-security notices via Firebase Cloud Messaging. Delivery timing depends on network and carrier availability.",
        "5. Changes & Governing Terms" to
            "ROYAL CLUB PRO may update these Terms & Conditions periodically to reflect security improvements or operational updates. Continued portal usage signifies acceptance of the revised terms."
    )

    LegalDocumentScreen(
        topBarTitle = "TERMS & CONDITIONS",
        documentTitle = "ROYAL CLUB PRO Membership Terms",
        lastUpdated = "Effective: December 2026",
        sections = sections,
        onBack = onBack
    )
}

@Composable
private fun LegalDocumentScreen(
    topBarTitle: String,
    documentTitle: String,
    lastUpdated: String,
    sections: List<Pair<String, String>>,
    onBack: () -> Unit
) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .cinematicBackground(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            RoyalTopBar(
                badge = RoyalPageBadge.LEGAL,
                title = tr(topBarTitle),
                subtitle = tr("Legal & Compliance"),
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RoyalCard(contentPadding = PaddingValues(20.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldContainer
                    ) {
                        Text(
                            text = tr(lastUpdated),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OnGoldContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr(documentTitle),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = MontserratFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = PurpleInk
                    )
                }

                sections.forEach { (heading, body) ->
                    RoyalCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Text(
                            text = tr(heading),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MainText
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr(body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                RoyalPrimaryButton(
                    text = tr("Back"),
                    onClick = onBack
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}
