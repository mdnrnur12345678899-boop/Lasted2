package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import com.example.R
import com.example.security.vault.SecureVault
import java.io.File
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.zip.ZipFile

internal object IntegrityGuard {

    private const val EXPECTED_PACKAGE = "com.rc.tools.rctools"
    private const val EXPECTED_APP_TITLE = "RCcreateFB"

    // Genuine SHA-256 certificate fingerprints (Uppercase, no colons)
    private const val RELEASE_CERT_SHA256 = "6D4AF56039BA9886837BB39051A1A8251CF7C3D55F919581EC19743454780072"
    private const val DEBUG_CERT_PRIMARY = "3CEA3BAE3439A8D9A2182DC7A5C1BFBE5BBBD15FE4ADE0CB8283A29C1BB142BA"
    private const val DEBUG_CERT_SECONDARY = "CE5AA85F116ECBB132041285774512A25A0126E30D6D2E05209568F342AAE781"
    private const val DEBUG_CERT_WORKSPACE = "4834F9F2D1F87B1F22DC00A554CCCCDD96F673984B82A933E9C7F6D3EC479CC8"

    private val validCertificateDigests = setOf(
        RELEASE_CERT_SHA256,
        DEBUG_CERT_PRIMARY,
        DEBUG_CERT_SECONDARY,
        DEBUG_CERT_WORKSPACE
    )

    private val blockedClasses = listOf(
        "bin.mt.signature.KillerApplication",
        "cc.binmt.signature.PmsHookApplication",
        "arm.StubApp",
        "np.App",
        "de.robv.android.xposed.XposedBridge",
        "com.saurik.substrate.MS$2",
        "io.va.exposed.ExposedApp"
    )

    private val expectedDrawables = listOf(
        R.drawable.ic_launcher_art_1796287939474,
        R.drawable.img_pp_female_1_1796293753944,
        R.drawable.img_pp_female_2_1796293754579,
        R.drawable.img_pp_male_1_1796293753858,
        R.drawable.img_pp_male_2_1796293754125,
        R.drawable.img_pp_nature_1_1796293755475
    )

    private fun sha256(bytes: ByteArray): ByteArray {
        return MessageDigest.getInstance("SHA-256").digest(bytes)
    }

    private fun sha256Hex(bytes: ByteArray): String {
        return sha256(bytes).joinToString("") { "%02X".format(it) }
    }

    private fun verifyStringHash(value: String, mseed: Int, masked: IntArray, stepMul: Int = 37): Boolean {
        if (value.isEmpty() || masked.size != 32) return false
        val actual = sha256(value.toByteArray(Charsets.UTF_8))
        for (i in 0 until 32) {
            val expectedByte = (masked[i] xor ((mseed + i * stepMul) and 0xFF)) and 0xFF
            if ((actual[i].toInt() and 0xFF) != expectedByte) return false
        }
        return true
    }

    private val expectedStringDigests: List<Pair<() -> String, Pair<Int, IntArray>>> = listOf(
        { Z.RC_BASE_URL } to (0xb6 to intArrayOf(
            0x7c, 0x98, 0x54, 0xa1, 0x74, 0xe9, 0x01, 0xc5, 0xc9, 0x52, 0xc3, 0xe5, 0xe5, 0x3b, 0x46, 0x81,
            0xed, 0xb4, 0x0a, 0xc9, 0xe0, 0xdb, 0x5f, 0xd3, 0x80, 0x3c, 0xf0, 0x30, 0x79, 0x5d, 0xd0, 0x62
        )),
        { Z.DEFAULT_RC_API_KEY } to (0xc7 to intArrayOf(
            0xff, 0x89, 0x92, 0xb6, 0xe3, 0xab, 0x02, 0xda, 0x9b, 0x31, 0x17, 0xaf, 0xdc, 0x53, 0xfd, 0x92,
            0x83, 0x0f, 0x02, 0x49, 0x82, 0x88, 0xe3, 0x6d, 0x35, 0x2c, 0xf9, 0x9a, 0xf2, 0x1c, 0x14, 0xdc
        )),
        { Z.TELEGRAM_URL } to (0x93 to intArrayOf(
            0x4f, 0x99, 0xaa, 0x9c, 0xe5, 0x6f, 0x8a, 0x17, 0x0d, 0xbf, 0x4b, 0xdd, 0xf6, 0xb2, 0x0f, 0xa1,
            0xad, 0x6f, 0x4e, 0x31, 0x3f, 0x94, 0x24, 0x34, 0x1d, 0xef, 0x5b, 0x0f, 0x72, 0xfe, 0xaf, 0xdd
        )),
        { Z.APP_TITLE } to (0xe8 to intArrayOf(
            0x5e, 0x45, 0x20, 0xa3, 0x5b, 0x62, 0xd8, 0xad, 0x9c, 0x29, 0xe2, 0xa1, 0xb8, 0xdc, 0x1a, 0x85,
            0xf2, 0x8b, 0xa8, 0xe6, 0x80, 0xb0, 0xcf, 0xbb, 0xf9, 0x14, 0xc3, 0xfa, 0x94, 0x54, 0xa6, 0x6a
        )),
        { Z.HUB_TITLE } to (0xf9 to intArrayOf(
            0xd8, 0x2e, 0x6a, 0xa6, 0x6b, 0xa1, 0xfa, 0x58, 0x02, 0xea, 0xa1, 0x66, 0xc0, 0x0f, 0xa1, 0xdf,
            0x9e, 0xb5, 0xe1, 0x49, 0x68, 0x99, 0x61, 0x99, 0xcb, 0x55, 0x9d, 0x1c, 0x8f, 0xcc, 0x90, 0x35
        )),
        { Z.TG_HANDLE } to (0x0a to intArrayOf(
            0x0d, 0x0f, 0x4d, 0x16, 0xfd, 0x4b, 0x3e, 0x5c, 0x3c, 0x91, 0x77, 0xac, 0x2e, 0x2b, 0xb8, 0x13,
            0x4d, 0x8e, 0x4f, 0xd9, 0xb0, 0x6b, 0xa2, 0x7c, 0x40, 0x30, 0xfd, 0x15, 0x04, 0x42, 0x52, 0xc4
        ))
    )

    private fun extractSignatures(context: Context): List<String> {
        val signatures = mutableListOf<String>()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val pi = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = pi.signingInfo
                if (signingInfo != null) {
                    val signers = if (signingInfo.hasMultipleSigners()) {
                        signingInfo.apkContentsSigners
                    } else {
                        signingInfo.signingCertificateHistory
                    }
                    if (signers != null) {
                        for (sig in signers) {
                            signatures.add(sha256Hex(sig.toByteArray()).uppercase())
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val pi = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                val signers = pi.signatures
                if (signers != null) {
                    for (sig in signers) {
                        signatures.add(sha256Hex(sig.toByteArray()).uppercase())
                    }
                }
            }
        } catch (_: Throwable) {}
        return signatures
    }

    private fun checkApkZipIntegrity(context: Context): Boolean {
        return try {
            val apkPath = context.packageCodePath ?: return true
            val apkFile = File(apkPath)
            if (!apkFile.exists() || !apkFile.canRead()) return true
            val zip = ZipFile(apkFile)
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                val name = entry.name.lowercase()
                // Injected hook / patch detection
                if (name.contains("binmt") || name.contains("mt_bin") || name.contains("classes.dex.bak") ||
                    name.contains("libmt.") || name.contains("killerapplication")
                ) {
                    zip.close()
                    return false
                }
            }
            zip.close()
            true
        } catch (_: Throwable) {
            true
        }
    }

    private fun checkBlockedClasses(): Boolean {
        for (className in blockedClasses) {
            try {
                Class.forName(className)
                return false
            } catch (_: ClassNotFoundException) {
                // Expected
            } catch (_: Throwable) {
                return false
            }
        }
        return true
    }

    /**
     * Checks all integrity dimensions:
     * 1. Application package identity.
     * 2. Signing certificate SHA-256 against authorized fingerprints.
     * 3. Anti-hook / PMS-hook class inspection.
     * 4. APK zip archive integrity (no injected MT / NP Manager assets).
     * 5. String constant & resource SHA-256 hash validation.
     * 6. Cryptographic SecureVault isolation validation.
     */
    @Volatile
    private var verifiedOnce = false

    fun isIntact(context: Context): Boolean {
        if (verifiedOnce) return true

        // 1. Package Name check
        if (context.packageName != EXPECTED_PACKAGE) {
            return false
        }

        // 2. Resource String check: app_name must match expected title
        val resAppName = try {
            context.getString(R.string.app_name)
        } catch (_: Throwable) {
            ""
        }
        if (resAppName != EXPECTED_APP_TITLE) {
            return false
        }

        // 3. Blocked Hook / Mod Classes
        if (!checkBlockedClasses()) {
            return false
        }

        // 4. APK Zip Archive integrity
        if (!checkApkZipIntegrity(context)) {
            return false
        }

        // 5. Signing Certificate check
        val currentSignatures = extractSignatures(context)
        if (currentSignatures.isNotEmpty()) {
            val isGenuine = currentSignatures.any { validCertificateDigests.contains(it) }
            if (!isGenuine) {
                return false
            }
        }

        // 6. Decrypted string digests validation (detects any DEX string alteration)
        for ((stringSupplier, pair) in expectedStringDigests) {
            val (mseed, masked) = pair
            val value = try {
                stringSupplier()
            } catch (_: Throwable) {
                return false
            }
            if (!verifyStringHash(value, mseed, masked)) {
                return false
            }
        }

        // 7. SecureVault cryptographic constants integrity
        if (!SecureVault.verifyVaultIntegrity()) {
            return false
        }

        verifiedOnce = true
        return true
    }

    /**
     * Enforces immediate termination and process destruction if tampering is detected.
     * Kicks attacker out of the app immediately without recovery.
     */
    fun verifyOrCrash(context: Context) {
        if (!isIntact(context)) {
            triggerFatalCrash("INTEGRITY_TAMPER_DETECTED")
        }
    }

    private fun triggerFatalCrash(reason: String): Nothing {
        try {
            Process.killProcess(Process.myPid())
        } catch (_: Throwable) {}
        try {
            Runtime.getRuntime().halt(1)
        } catch (_: Throwable) {}
        try {
            System.exit(0)
        } catch (_: Throwable) {}
        throw SecurityException("Fatal Integrity Violation: $reason")
    }
}
