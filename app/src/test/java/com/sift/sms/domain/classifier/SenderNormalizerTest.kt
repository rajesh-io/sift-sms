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
}
