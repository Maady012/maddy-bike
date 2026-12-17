#!/bin/bash
set -e

# Android SDK already in base image
# Install Firebase CLI and Vercel CLI
npm install -g firebase-tools vercel

# Accept licenses
yes | sdkmanager --licenses

# Pre-cache Gradle dependencies
./gradlew :app:dependencies --no-daemon --max-workers=2 --no-parallel

echo "Dev container setup complete!"
echo "To build: ./gradlew :app:assembleDebug --no-daemon --max-workers=2 --no-parallel"
echo "To test: ./gradlew :app:testDebugUnitTest --no-daemon --max-workers=2 --no-parallel"