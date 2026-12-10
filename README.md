# Digital Wallet Android

A new Android digital wallet project for the Nigerian market.

## Planned services
- Wallet balance, funding and transaction history
- E-pin, airtime/VTU and data subscriptions
- TV subscriptions and electricity tokens
- Bank transfers and withdrawals
- Bank account verification and account-name enquiry

## Development status
The first milestone is a clean Android starter app and automated debug build. Screens initially use demo-only data; no real transactions are processed.

## Security
This repository contains Android client source only. Never commit API keys, provider secrets, database credentials, signing keys, or production configuration. Provider integrations and transaction authorization must be implemented behind a secure backend. Test credentials belong in protected backend environment variables or approved secret storage, never in the Android app.

## Build
The GitHub Actions workflow installs the configured JDK and Gradle versions, runs Android unit tests, assembles the debug APK, and uploads the APK as a workflow artifact.
