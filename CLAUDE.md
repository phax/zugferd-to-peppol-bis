# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build

- Java 17 baseline (inherited from `com.helger:parent-pom`); CI builds on 17, 21 and 25.
- `mvn clean install` builds everything; the CLI fat jar is `zugferd-to-peppol-bis-cli/target/zugferd-to-peppol-bis-cli-full.jar`.
- Single test (JUnit 4): `mvn -pl zugferd-to-peppol-bis-lib test -Dtest=ZugferdToPeppolConverterTest`

## Architecture

- `zugferd-to-peppol-bis-lib` is thin glue: kaltblut (hybrid PDF validate / detect / extract) → en16931-cii2ubl (CII D16B → UBL 2.1) → phive-rules-peppol (Peppol BIS Billing 3 validation). `zugferd-to-peppol-bis-cli` is a picocli wrapper around it.
- Mapping bugs (CII → UBL) and hybrid PDF handling bugs belong upstream in en16931-cii2ubl or kaltblut. Do not patch them locally in this repo.
- `ZugferdToPeppolConverter` has separate, duplicated Invoice and CreditNote branches. Every change must be applied to both.
- Never invent Peppol data that ZUGFeRD does not carry (seller/buyer endpoint, buyer reference). It is only filled from explicit settings and only where the UBL lacks it - see the table in `README.md`.
- `PeppolBisBillingValidator` takes the VESIDs from a dated class (`PeppolValidation2026_05`) and resolves them with the `LATEST_ACTIVE` pseudo version. When phive-rules-peppol ships a newer release class, switch to it, or resolve the "latest-active" pseudo version without referencing a dated class.
- The library depends only on `kaltblut-core`, which has no PDF/A-3 validator (only an INFORMATION finding). `kaltblut-verapdf` provides it via ServiceLoader; the CLI includes it and the shade plugin needs `ServicesResourceTransformer` for that.

## Docker

- `zugferd-to-peppol-bis-cli/Dockerfile` (Temurin 25 JRE, `WORKDIR /data`) always downloads `zugferd-to-peppol-bis-cli-<VERSION>-shaded.jar` from the GitHub release `zugferd-to-peppol-bis-parent-pom-<VERSION>`, never from `target/`. Image `phelger/zugferd-to-peppol-bis`, built and pushed manually with `docker/build-all.sh [version]` (amd64 + arm64); the default version is a constant in the script - bump it on release. No CI.
- The image build has a training run for the JDK 25 AOT cache (`-XX:AOTCacheOutput`, used via `-XX:AOTCache` in the `ENTRYPOINT`); its JVM options must stay identical to those of the `ENTRYPOINT`. It converts `XRECHNUNG_Einfach.pdf` downloaded from the kaltblut tag `kaltblut-parent-pom-1.0.0` and must end with exit code 0, otherwise the image build fails.

## Tests

- There are no test files in this repo: inputs come from the `kaltblut-testfiles` jar and are generated on the fly with phlox (`ZugferdToPeppolPhloxIntegrationTest`).
- Tests run the real Peppol validation and tolerate specific rule IDs via allow-lists. On a new Peppol failure, fix the conversion first; extend an allow-list only for data the source invoice genuinely lacks, and state why in a comment.

## Release notes

- No wiki checkout exists, so "News and noteworthy" lives in `README.md`.
