package com.cloudgaminghub.app.core.data.updater

/**
 * Pure semantic version parser and comparator (Android-free for JVM unit tests).
 */
data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: String? = null,
) : Comparable<SemVer> {

    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        return when {
            preRelease == other.preRelease -> 0
            preRelease == null -> 1 // stable > pre-release
            other.preRelease == null -> -1
            else -> comparePreRelease(preRelease, other.preRelease)
        }
    }

    private fun comparePreRelease(a: String, b: String): Int {
        val pa = a.split(".")
        val pb = b.split(".")
        val max = maxOf(pa.size, pb.size)
        for (i in 0 until max) {
            val ta = pa.getOrNull(i) ?: return -1
            val tb = pb.getOrNull(i) ?: return 1
            val na = ta.toIntOrNull()
            val nb = tb.toIntOrNull()
            val cmp = when {
                na != null && nb != null -> na.compareTo(nb)
                na != null -> -1
                nb != null -> 1
                else -> ta.compareTo(tb)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }

    companion object {
        private val regex = Regex("""^v?(\d+)(?:\.(\d+))?(?:\.(\d+))?(?:-([0-9A-Za-z.-]+))?(?:\+[0-9A-Za-z.-]+)?$""")

        fun parse(raw: String): SemVer? {
            val cleaned = raw.trim()
            val match = regex.matchEntire(cleaned) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].toIntOrNull() ?: 0
            val patch = match.groupValues[3].toIntOrNull() ?: 0
            val pre = match.groupValues[4].takeIf { it.isNotEmpty() }
            return SemVer(major, minor, patch, pre)
        }

        fun isNewer(remoteTag: String, currentVersion: String): Boolean {
            val remote = parse(remoteTag) ?: return false
            val current = parse(currentVersion) ?: return false
            return remote > current
        }
    }
}
