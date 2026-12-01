package dk.Android.Cpmonster.StreamPlayer.playback

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import dk.Android.Cpmonster.StreamPlayer.util.StreamLog
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import kotlin.coroutines.resume

/**
 * Lazy, failure-tolerant access to [CastContext].
 *
 * Returns null (and never throws) on Android Automotive, without Google Play Services,
 * or if the Cast framework fails to initialise. The result is cached per process.
 */
object CastSupport {
    private const val TAG = "CastSupport"

    // CastContext is itself a process-wide singleton holding the application context; no leak.
    @SuppressLint("StaticFieldLeak")
    @Volatile private var castContext: CastContext? = null
    @Volatile private var unavailable = false

    private val initExecutor: Executor by lazy { Executors.newSingleThreadExecutor() }

    /** Cheap synchronous check; does not initialise the Cast framework. */
    fun isSupported(context: Context): Boolean {
        if (unavailable) return false
        if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE)) return false
        return runCatching {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        }.getOrDefault(false)
    }

    /** Already-initialised instance, or null. Never triggers initialisation. */
    fun getIfInitialized(): CastContext? = castContext

    suspend fun get(context: Context): CastContext? {
        castContext?.let { return it }
        val app = context.applicationContext
        if (!isSupported(app)) {
            unavailable = true
            StreamLog.i(TAG, "Cast not supported on this device (Automotive or no Play Services).")
            return null
        }
        val result = try {
            suspendCancellableCoroutine<CastContext?> { cont ->
                CastContext.getSharedInstance(app, initExecutor)
                    .addOnSuccessListener { cont.resume(it) }
                    .addOnFailureListener { e ->
                        StreamLog.e(TAG, "CastContext init failed", e)
                        cont.resume(null)
                    }
            }
        } catch (e: Exception) {
            StreamLog.e(TAG, "CastContext init threw", e)
            null
        }
        if (result == null) unavailable = true else castContext = result
        return result
    }
}
