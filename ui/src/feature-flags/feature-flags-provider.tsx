import * as React from 'react';
import { OpenFeatureProvider } from '@openfeature/react-sdk';
import { OpenFeature } from '@openfeature/web-sdk';
import { GeoviiteFeatureFlagProvider } from 'feature-flags/geoviite-feature-flag-provider';

OpenFeature.setProvider(new GeoviiteFeatureFlagProvider());

export const FeatureFlagsProvider: React.FC<React.PropsWithChildren> = ({ children }) => {
    return <OpenFeatureProvider>{children}</OpenFeatureProvider>;
};
