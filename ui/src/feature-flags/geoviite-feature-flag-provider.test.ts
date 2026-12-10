import { afterEach, describe, expect, it, jest } from '@jest/globals';
import { ErrorCode, ProviderEvents, StandardResolutionReasons } from '@openfeature/web-sdk';
import { getFeatureFlags } from 'common/common-api';
import { GeoviiteFeatureFlagProvider } from 'feature-flags/geoviite-feature-flag-provider';

jest.mock('common/common-api', () => ({ getFeatureFlags: jest.fn() }));

const mockedGetFeatureFlags = jest.mocked(getFeatureFlags);

afterEach(() => {
    jest.useRealTimers();
    jest.clearAllMocks();
});

describe('GeoviiteFeatureFlagProvider', () => {
    it('loads boolean flags and refreshes changed values', async () => {
        jest.useFakeTimers();
        mockedGetFeatureFlags
            .mockResolvedValueOnce({ 'ratko-push-enabled': false })
            .mockResolvedValueOnce({ 'ratko-push-enabled': true });

        const provider = new GeoviiteFeatureFlagProvider();
        const configurationChanged = jest.fn();
        provider.events.addHandler(ProviderEvents.ConfigurationChanged, configurationChanged);

        await provider.initialize();
        expect(
            provider.resolveBooleanEvaluation('ratko-push-enabled', true, {}, console).value,
        ).toBe(false);

        await jest.advanceTimersByTimeAsync(5 * 60 * 1000);
        expect(
            provider.resolveBooleanEvaluation('ratko-push-enabled', false, {}, console).value,
        ).toBe(true);
        expect(configurationChanged).toHaveBeenCalledTimes(2);

        await provider.onClose();
    });

    it('returns OpenFeature errors for missing flags and unsupported types', async () => {
        mockedGetFeatureFlags.mockResolvedValueOnce({ 'ratko-push-enabled': false });
        const provider = new GeoviiteFeatureFlagProvider();
        await provider.initialize();

        expect(provider.resolveBooleanEvaluation('missing-flag', true, {}, console)).toMatchObject({
            value: true,
            reason: StandardResolutionReasons.ERROR,
            errorCode: ErrorCode.FLAG_NOT_FOUND,
        });
        expect(provider.resolveStringEvaluation('flag', 'default', {}, console)).toMatchObject({
            value: 'default',
            reason: StandardResolutionReasons.ERROR,
            errorCode: ErrorCode.TYPE_MISMATCH,
        });

        await provider.onClose();
    });
});
