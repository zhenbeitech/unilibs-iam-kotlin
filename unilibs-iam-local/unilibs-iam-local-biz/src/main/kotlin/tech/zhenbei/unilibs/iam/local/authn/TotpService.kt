package tech.zhenbei.unilibs.iam.local.authn


import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.time.Instant
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * RFC 6238 TOTP（SHA1 / 6 位 / 30s 步长）——认证器 App（Google Authenticator 等）
 * 的通用参数集。纯 JDK 实现：Base32 编解码 + javax.crypto HMAC，不引第三方依赖。
 *
 * <p>verify 容忍 ±1 步（30s）时钟漂移，覆盖手机与服务器之间的常规偏差；
 * 比对走 {@link java.security.MessageDigest#isEqual}（恒时，防时序侧信道）。
 */
class TotpService @JvmOverloads constructor(private val issuer: String = "IAM") {
    init {
        require(issuer.isNotBlank()) { "TOTP issuer is required" }
    }

    /**
     * 生成新密钥：20 随机字节 → Base32（32 字符，无填充）。
     */
    fun generateSecret(): String {
        val raw = ByteArray(SECRET_BYTES)
        RANDOM.nextBytes(raw)
        return base32Encode(raw)
    }

    /**
     * 标准 otpauth 迁移 URL（认证器扫码导入用）。
     */
    fun otpauthUrl(secret: String, accountName: String?): String {
        return "otpauth://totp/" + urlEncode(issuer + ":" + accountName) +
                "?secret=" + secret +
                "&issuer=" + urlEncode(issuer) +
                "&algorithm=SHA1&digits=" + DIGITS + "&period=" + STEP_SECONDS
    }

    /**
     * 校验动态码（±1 步容错）；secret/code 任一为空即 false。
     */
    fun verify(base32Secret: String?, code: String?, now: Instant): Boolean {
        if (base32Secret == null || base32Secret.isBlank()
            || code == null || !code.matches(Regex("\\d{" + DIGITS + "}"))
        ) {
            return false
        }
        val currentStep = now.epochSecond / STEP_SECONDS
        val key = base32Decode(base32Secret)
        for (skew in -ALLOWED_SKEW_STEPS..ALLOWED_SKEW_STEPS) {
            if (constantTimeEquals(key, currentStep + skew, code)) {
                return true
            }
        }
        return false
    }

    /**
     * 供测试/展示用的当前期望码（生产验证不经过此路径）。
     */
    fun currentCode(base32Secret: String, now: Instant): String {
        val step = now.epochSecond / STEP_SECONDS
        return hotp(base32Decode(base32Secret), step)
    }

    // ------------------------------------------------------------------
    // 内部：RFC 4226 HOTP 截断 + 恒时比对
    // ------------------------------------------------------------------

    private fun constantTimeEquals(key: ByteArray, step: Long, code: String): Boolean {
        return java.security.MessageDigest.isEqual(
            hotp(key, step).toByteArray(java.nio.charset.StandardCharsets.US_ASCII),
            code.toByteArray(java.nio.charset.StandardCharsets.US_ASCII)
        )
    }

    /**
     * RFC 4226 §5.3：HMAC-SHA1 → 动态截断 → 6 位十进制（前导零保留）。
     */
    private fun hotp(key: ByteArray, step: Long): String {
        return try {
            // 登录频次的低频路径，直接新建 Mac（clone() 受检异常且线程安全收益有限）
            val mac = Mac.getInstance("HmacSHA1")
            mac.init(SecretKeySpec(key, "HmacSHA1"))
            val digest = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array())
            val offset = digest[digest.size - 1].toInt() and 0x0F
            val binary = ((digest[offset].toInt() and 0x7F) shl 24) or
                    ((digest[offset + 1].toInt() and 0xFF) shl 16) or
                    ((digest[offset + 2].toInt() and 0xFF) shl 8) or
                    (digest[offset + 3].toInt() and 0xFF)
            val modulus = Math.pow(10.0, DIGITS.toDouble()).toInt()
            String.format("%0" + DIGITS + "d", binary % modulus)
        } catch (e: GeneralSecurityException) {
            throw IllegalStateException("TOTP 计算失败", e)
        }
    }

    // ------------------------------------------------------------------
    // 内部：RFC 4648 Base32（无填充）
    // ------------------------------------------------------------------

    /**
     * 极简 ByteArrayOutputStream（避免每次解码扩容语义纠缠，容量上界已知）。
     */
    private class ByteArrayOutputStreamish(capacity: Int) {
        private var data = ByteArray(Math.max(1, capacity))
        private var size = 0

        fun write(b: Int) {
            if (size == data.size) {
                val grown = ByteArray(data.size * 2)
                System.arraycopy(data, 0, grown, 0, data.size)
                data = grown
            }
            data[size++] = b.toByte()
        }

        fun toByteArray(): ByteArray {
            val result = ByteArray(size)
            System.arraycopy(data, 0, result, 0, size)
            return result
        }
    }

    companion object {
        private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        private const val STEP_SECONDS = 30L
        private const val DIGITS = 6

        /**
         * 生成密钥的字节数（Base32 后 32 字符，认证器展示友好）
         */
        private const val SECRET_BYTES = 20

        /**
         * 验证时容忍的步长偏移（±1 步 = ±30s）
         */
        private const val ALLOWED_SKEW_STEPS = 1

        private val RANDOM = SecureRandom()

        /**
         * otpauth label 段的百分号编码（URLEncoder 的 + 号转 %20，空格语义不变）。
         */
        private fun urlEncode(raw: String): String {
            return java.net.URLEncoder.encode(raw, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20")
        }

        @JvmStatic
        fun base32Encode(data: ByteArray): String {
            val out = StringBuilder((data.size * 8 + 4) / 5)
            var buffer = 0
            var bits = 0
            for (b in data) {
                buffer = (buffer shl 8) or (b.toInt() and 0xFF)
                bits += 8
                while (bits >= 5) {
                    out.append(BASE32_ALPHABET[(buffer shr (bits - 5)) and 0x1F])
                    bits -= 5
                }
            }
            if (bits > 0) {
                out.append(BASE32_ALPHABET[(buffer shl (5 - bits)) and 0x1F])
            }
            return out.toString()
        }

        @JvmStatic
        fun base32Decode(input: String): ByteArray {
            val clean = input.trim().replace("=", "").replace(" ", "").uppercase()
            val out = ByteArrayOutputStreamish(clean.length * 5 / 8)
            var buffer = 0
            var bits = 0
            for (c in clean.toCharArray()) {
                val value = BASE32_ALPHABET.indexOf(c)
                if (value < 0) {
                    throw IllegalArgumentException("非法 Base32 字符: " + c)
                }
                buffer = (buffer shl 5) or value
                bits += 5
                if (bits >= 8) {
                    out.write((buffer shr (bits - 8)) and 0xFF)
                    bits -= 8
                }
            }
            return out.toByteArray()
        }
    }
}
