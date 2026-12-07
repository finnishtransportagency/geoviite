package fi.fta.geoviite.infra.featureflag

import dev.openfeature.sdk.ErrorCode
import dev.openfeature.sdk.EvaluationContext
import dev.openfeature.sdk.FeatureProvider
import dev.openfeature.sdk.Metadata
import dev.openfeature.sdk.ProviderEvaluation
import dev.openfeature.sdk.Reason
import dev.openfeature.sdk.Value
import java.util.Collections
import java.util.concurrent.atomic.AtomicReference

abstract class GeoviiteFeatureFlagProvider : FeatureProvider {
    private val flags = AtomicReference<Map<String, FeatureFlag>?>(null)

    fun uiFlags(): Map<String, Boolean> =
        flags.get().orEmpty().filterValues { flag -> flag.ui }.mapValues { (_, flag) -> flag.value }

    protected fun replaceFlags(newFlags: Map<String, FeatureFlag>) {
        flags.set(Collections.unmodifiableMap(newFlags.toMap()))
    }

    override fun getMetadata(): Metadata = Metadata { "GeoviiteFeatureFlagProvider" }

    override fun getBooleanEvaluation(
        key: String,
        defaultValue: Boolean?,
        ctx: EvaluationContext,
    ): ProviderEvaluation<Boolean> {
        val snapshot = flags.get() ?: return error(defaultValue, ErrorCode.PROVIDER_NOT_READY, "Flags are not loaded")
        val flag = snapshot[key] ?: return error(defaultValue, ErrorCode.FLAG_NOT_FOUND, "Flag '$key' was not found")

        return ProviderEvaluation.builder<Boolean>().value(flag.value).reason(Reason.CACHED.toString()).build()
    }

    override fun getStringEvaluation(
        key: String,
        defaultValue: String?,
        ctx: EvaluationContext,
    ): ProviderEvaluation<String> = typeMismatch(defaultValue)

    override fun getIntegerEvaluation(
        key: String,
        defaultValue: Int?,
        ctx: EvaluationContext,
    ): ProviderEvaluation<Int> = typeMismatch(defaultValue)

    override fun getDoubleEvaluation(
        key: String,
        defaultValue: Double?,
        ctx: EvaluationContext,
    ): ProviderEvaluation<Double> = typeMismatch(defaultValue)

    override fun getObjectEvaluation(
        key: String,
        defaultValue: Value?,
        ctx: EvaluationContext,
    ): ProviderEvaluation<Value> = typeMismatch(defaultValue)

    private fun <T> typeMismatch(defaultValue: T?): ProviderEvaluation<T> =
        error(defaultValue, ErrorCode.TYPE_MISMATCH, "Only boolean feature flags are supported")

    private fun <T> error(defaultValue: T?, errorCode: ErrorCode, message: String): ProviderEvaluation<T> =
        ProviderEvaluation.builder<T>()
            .value(defaultValue)
            .reason(Reason.ERROR.toString())
            .errorCode(errorCode)
            .errorMessage(message)
            .build()
}
