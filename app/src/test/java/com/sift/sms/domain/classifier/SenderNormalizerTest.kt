package com.sift.sms.domain.classifier

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SenderNormalizerTest {

    @Test
    fun `extracts DLT entity with and without suffix`() {
        assertThat(SenderNormalizer.extractDltEntity("VM-HDFCBK")).isEqualTo("HDFCBK")
        assertThat(SenderNormalizer.extractDltEntity("bp-myntra-p")).isEqualTo("MYNTRA")
        assertThat(SenderNormalizer.extractDltEntity("AD-SBIINB-S")).isEqualTo("SBIINB")
    }

    @Test
    fun `extracts DLT suffix`() {
        assertThat(SenderNormalizer.extractDltSuffix("BP-MYNTRA-P")).isEqualTo("P")
        assertThat(SenderNormalizer.extractDltSuffix("VM-HDFCBK-T")).isEqualTo("T")
        assertThat(SenderNormalizer.extractDltSuffix("VM-HDFCBK")).isNull()
    }

    @Test
    fun `normalizes phone numbers consistently`() {
        assertThat(SenderNormalizer.normalizeForKey("+91 98765-43210")).isEqualTo("9876543210")
        assertThat(SenderNormalizer.normalizeForKey("09876543210")).isEqualTo("9876543210")
        assertThat(SenderNormalizer.normalizeForKey("9876543210")).isEqualTo("9876543210")
    }

    @Test
    fun `identifies alphanumeric vs numeric senders`() {
        assertThat(SenderNormalizer.isAlphanumericSender("VM-HDFCBK")).isTrue()
        assertThat(SenderNormalizer.isAlphanumericSender("AMZPAY")).isTrue()
        assertThat(SenderNormalizer.isAlphanumericSender("+919876543210")).isFalse()
    }

    @Test
    fun `canReplyToSender disables automated headers and short codes`() {
        assertThat(SenderNormalizer.canReplyToSender("VM-HDFCBK")).isFalse()
        assertThat(SenderNormalizer.canReplyToSender("BP-MYNTRA-P")).isFalse()
        assertThat(SenderNormalizer.canReplyToSender("56161")).isFalse()
        assertThat(SenderNormalizer.canReplyToSender("+919876543210")).isTrue()
        assertThat(SenderNormalizer.canReplyToSender("9876543210")).isTrue()
    }

    @Test
    fun `extractLinks parses unique URLs and trims trailing punctuation`() {
        val text = "Track order at https://amzn.in/d/abc123. Or visit www.example.com/help, thanks!"
        val links = SenderNormalizer.extractLinks(text)
        assertThat(links).containsExactly("https://amzn.in/d/abc123", "www.example.com/help").inOrder()
    }

    @Test
    fun `extractLinks returns all four unique links and drops duplicates`() {
        val text = "1) https://one.com 2) https://two.com 3) https://three.com 4) https://four.com dup: https://one.com"
        val links = SenderNormalizer.extractLinks(text)
        assertThat(links).containsExactly(
            "https://one.com",
            "https://two.com",
            "https://three.com",
            "https://four.com"
        ).inOrder()
    }
}
