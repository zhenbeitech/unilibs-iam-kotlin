package tech.zhenbei.unilibs.iam.local.authn


import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.nio.charset.StandardCharsets
import java.time.Instant

/**
 * RFC 6238 附录 B 参考向量（SHA1，secret=ASCII "12345678901234567890"）。
 * RFC 向量为 8 位，取后 6 位即本实现的 6 位口径。
 */
class TotpServiceTest {

    private val totp = TotpService()

    @Test
    fun rfc6238_reference_vectors() {
        assertThat(totp.currentCode(RFC_SECRET, Instant.ofEpochSecond(59L))).isEqualTo("287082")
        assertThat(totp.currentCode(RFC_SECRET, Instant.ofEpochSecond(1111111109L))).isEqualTo("081804")
        assertThat(totp.currentCode(RFC_SECRET, Instant.ofEpochSecond(1234567890L))).isEqualTo("005924")
        assertThat(totp.currentCode(RFC_SECRET, Instant.ofEpochSecond(2000000000L))).isEqualTo("279037")
        assertThat(totp.currentCode(RFC_SECRET, Instant.ofEpochSecond(20000000000L))).isEqualTo("353130")
    }

    @Test
    fun verify_accepts_current_code_and_one_step_skew() {
        val now = Instant.ofEpochSecond(1111111109L)
        // 当前步
        assertThat(totp.verify(RFC_SECRET, "081804", now)).isTrue()
        // 前一步/后一步（±30s 时钟漂移容忍）：用生成器求相邻步期望码再验证
        val prev = totp.currentCode(RFC_SECRET, now.minusSeconds(30))
        val next = totp.currentCode(RFC_SECRET, now.plusSeconds(30))
        assertThat(totp.verify(RFC_SECRET, prev, now)).isTrue()
        assertThat(totp.verify(RFC_SECRET, next, now)).isTrue()
    }

    @Test
    fun verify_rejects_wrong_or_malformed_code() {
        val now = Instant.ofEpochSecond(1111111109L)
        // ±1 步之外的旧码
        val stale = totp.currentCode(RFC_SECRET, now.minusSeconds(90))
        assertThat(totp.verify(RFC_SECRET, stale, now)).isFalse()
        assertThat(totp.verify(RFC_SECRET, "000000", now)).isFalse()
        assertThat(totp.verify(RFC_SECRET, "08180", now)).isFalse()
        assertThat(totp.verify(RFC_SECRET, "08180a", now)).isFalse()
        assertThat(totp.verify(RFC_SECRET, null, now)).isFalse()
        assertThat(totp.verify(null, "081804", now)).isFalse()
        assertThat(totp.verify("", "081804", now)).isFalse()
    }

    @Test
    fun generated_secret_round_trips() {
        val secret = totp.generateSecret()
        // 20 字节 → 32 个 Base32 字符（无填充）
        assertThat(secret).hasSize(32).matches("[A-Z2-7]+")
        val expected = totp.currentCode(secret, Instant.ofEpochSecond(59L))
        assertThat(totp.verify(secret, expected, Instant.ofEpochSecond(59L))).isTrue()
    }

    @Test
    fun otpauth_url_carries_secret_issuer_and_params() {
        val url = totp.otpauthUrl(RFC_SECRET, "root")
        assertThat(url).startsWith("otpauth://totp/")
            .contains("IAM%3Aroot")
            .contains("secret=" + RFC_SECRET)
            .contains("issuer=IAM")
            .contains("digits=6")
            .contains("period=30")
            .contains("algorithm=SHA1")
    }

    @Test
    fun base32_codec_matches_rfc4648_vector() {
        // RFC 4648 §10 参考向量（本实现不产填充，比对去 '=' 形态）
        assertThat(TotpService.base32Encode("f".toByteArray(StandardCharsets.US_ASCII))).isEqualTo("MY")
        assertThat(TotpService.base32Encode("fo".toByteArray(StandardCharsets.US_ASCII))).isEqualTo("MZXQ")
        assertThat(TotpService.base32Encode("foo".toByteArray(StandardCharsets.US_ASCII))).isEqualTo("MZXW6")
        assertThat(TotpService.base32Encode("foob".toByteArray(StandardCharsets.US_ASCII))).isEqualTo("MZXW6YQ")
        assertThat(TotpService.base32Encode("fooba".toByteArray(StandardCharsets.US_ASCII))).isEqualTo("MZXW6YTB")
        assertThat(TotpService.base32Encode("foobar".toByteArray(StandardCharsets.US_ASCII))).isEqualTo("MZXW6YTBOI")
        // 解码容错：容忍小写与填充；往返一致
        assertThat(TotpService.base32Decode("mzxw6ytboi======")).isEqualTo("foobar".toByteArray(StandardCharsets.US_ASCII))
        assertThat(
            TotpService.base32Decode(TotpService.base32Encode(RFC_SECRET.toByteArray(StandardCharsets.US_ASCII))),
        )
            .isEqualTo(RFC_SECRET.toByteArray(StandardCharsets.US_ASCII))
    }

    companion object {

        /**
         * "12345678901234567890" 的 Base32（RFC 6238 测试密钥）。
         */
        private const val RFC_SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
    }
}
