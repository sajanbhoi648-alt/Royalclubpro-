package com.example.ui.i18n

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HinglishDetectorTest {

    @Test
    fun englishNoticesStayEnglish() {
        assertFalse(HinglishDetector.looksLikeHinglish(
            "LIMIT: Minimum Bid 10 Maximum Bid 10000-Royal ClubMatka never asks for your OTP"
        ))
        assertFalse(HinglishDetector.looksLikeHinglish(
            "Maintenance is in progress. Please try again after 10 minutes."
        ))
        assertFalse(HinglishDetector.looksLikeHinglish(
            "Welcome to our family and stay tuned for new updates."
        ))
        assertFalse(HinglishDetector.looksLikeHinglish(
            "Please check the market result for Gaya and Patna."
        ))
        assertFalse(HinglishDetector.looksLikeHinglish(
            "New deposit and withdrawal rules are available in the app."
        ))
        assertFalse(HinglishDetector.looksLikeHinglish(
            "Keep the door mat and band in the office."
        ))
    }

    @Test
    fun hinglishNoticesAreDetected() {
        assertTrue(HinglishDetector.looksLikeHinglish(
            "Royal Club Matka kabhi bhi aapka OTP nahi mangta"
        ))
        assertTrue(HinglishDetector.looksLikeHinglish(
            "Kalyan market aaj band rahega, apna balance check karein"
        ))
        assertTrue(HinglishDetector.looksLikeHinglish(
            "Naya update jald aa raha hai"
        ))
        assertTrue(HinglishDetector.looksLikeHinglish(
            "Bid mat karo, paisa kata jayega"
        ))
    }
}
