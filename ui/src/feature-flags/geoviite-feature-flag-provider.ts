import {
    ErrorCode,
    OpenFeatureEventEmitter,
    ProviderEvents,
    StandardResolutionReasons,
} from '@openfeature/web-sdk';
import type {
    EvaluationContext,
    JsonValue,
    Logger,
    Provider,
    ResolutionDetails,
} from '@openfeature/web-sdk';
import { getFeatureFlags } from 'common/common-api';

const FLAG_REFRESH_INTERVAL_MS = 5 * 60 * 1000;

export class GeoviiteFeatureFlagProvider implements Provider {
    readonly metadata = { name: 'Geoviite Feature Flag Provider' } as const;
    readonly runsOn = 'client';
    readonly events = new OpenFeatureEventEmitter();

    private flags: Record<string, boolean> | undefined;
    private refreshInterval: number | undefined;
    private isRefreshing = false;

    async initialize(): Promise<void> {
        this.refreshInterval ??= window.setInterval(
            () => void this.refreshFlags(),
            FLAG_REFRESH_INTERVAL_MS,
        );
        await this.refreshFlags();
    }

    async onClose(): Promise<void> {
        if (this.refreshInterval !== undefined) {
            window.clearInterval(this.refreshInterval);
            this.refreshInterval = undefined;
        }
    }

    resolveBooleanEvaluation(
        flagKey: string,
        defaultValue: boolean,
        _context: EvaluationContext,
        _logger: Logger,
    ): ResolutionDetails<boolean> {
        if (this.flags === undefined) {
            return this.error(
                defaultValue,
                ErrorCode.PROVIDER_NOT_READY,
                'Feature flags have not been loaded',
            );
        }

        const value = Object.hasOwn(this.flags, flagKey) ? this.flags[flagKey] : undefined;
        if (value === undefined) {
            return this.error(
                defaultValue,
                ErrorCode.FLAG_NOT_FOUND,
                `Flag '${flagKey}' was not found`,
            );
        }

        return { value, reason: StandardResolutionReasons.CACHED };
    }

    resolveStringEvaluation(
        _flagKey: string,
        defaultValue: string,
        _context: EvaluationContext,
        _logger: Logger,
    ): ResolutionDetails<string> {
        return this.typeMismatch(defaultValue);
    }

    resolveNumberEvaluation(
        _flagKey: string,
        defaultValue: number,
        _context: EvaluationContext,
        _logger: Logger,
    ): ResolutionDetails<number> {
        return this.typeMismatch(defaultValue);
    }

    resolveObjectEvaluation<T extends JsonValue>(
        _flagKey: string,
        defaultValue: T,
        _context: EvaluationContext,
        _logger: Logger,
    ): ResolutionDetails<T> {
        return this.typeMismatch(defaultValue);
    }

    private async refreshFlags(): Promise<void> {
        if (this.isRefreshing) return;
        this.isRefreshing = true;

        try {
            const flags = await getFeatureFlags();
            const nextFlags = { ...flags };
            const flagKeys = new Set([...Object.keys(this.flags ?? {}), ...Object.keys(nextFlags)]);
            const flagsChanged = [...flagKeys].filter(
                (key) => this.flags?.[key] !== nextFlags[key],
            );

            if (this.flags !== undefined && flagsChanged.length === 0) return;

            this.flags = nextFlags;
            this.events.emit(ProviderEvents.ConfigurationChanged, { flagsChanged });
        } catch (error: unknown) {
            console.error('Failed to refresh OpenFeature flags', error);
        } finally {
            this.isRefreshing = false;
        }
    }

    private typeMismatch<T>(defaultValue: T): ResolutionDetails<T> {
        return this.error(
            defaultValue,
            ErrorCode.TYPE_MISMATCH,
            'Only boolean feature flags are supported',
        );
    }

    private error<T>(
        defaultValue: T,
        errorCode: ErrorCode,
        errorMessage: string,
    ): ResolutionDetails<T> {
        return {
            value: defaultValue,
            reason: StandardResolutionReasons.ERROR,
            errorCode,
            errorMessage,
        };
    }
}
