# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build

- Java 21 baseline (`java.version` set in the parent POM, overriding the 17 of `com.helger:parent-pom`); CI builds on 21 and 25.
- `mvn clean install` builds everything; the CLI fat jar is `zugferd-to-peppol-bis-cli/target/zugferd-to-peppol-bis-cli-full.jar`.
- Single test (JUnit 4): `mvn -pl zugferd-to-peppol-bis-lib test -Dtest=ZugferdToPeppolConverterTest`

## Architecture

- The opposite direction is the sibling project `../peppol-bis-to-zugferd`; keep both structurally aligned.
- `zugferd-to-peppol-bis-lib` is thin glue: kaltblut (hybrid PDF validate / detect / extract) → en16931-cii2ubl (CII D16B → UBL 2.1) → phive-rules-peppol (Peppol BIS Billing 3 validation). `zugferd-to-peppol-bis-cli` is a picocli wrapper around it.
- Before the mapping, DDD determines the CII document type; if `PredefinedDocumentTypeIdentifierManager` (peppol-id) knows it and its state is not REMOVED, the CII is kept (PDF embedded as BG-24 with type code 916, endpoints / buyer reference applied) and validated by `CIIValidator` (`urn:cen.eu:en16931:2017` → ZUGFeRD EN 16931 latest active, otherwise DDD's VESID). No rules found → UBL. `setForceUBLConversion` / `--force-ubl` always maps. The lookup key of `PredefinedDocumentTypeIdentifierManager` is the URI encoded ID including the scheme (`getURIEncoded ()`, not `getValue ()`).
- `peppol-commons-bom` is imported explicitly so that the newest code list is used (DDD pulls an older one); bump `peppol-commons.version` when a new code list is released.
- Mapping bugs (CII → UBL) and hybrid PDF handling bugs belong upstream in en16931-cii2ubl or kaltblut. Do not patch them locally in this repo.
- `ZugferdToPeppolConverter` has separate, duplicated Invoice and CreditNote branches, plus the CII branch (`_keepCII`). Every change of the enrichment (PDF, endpoints, buyer reference) must be applied to all three.
- Never invent Peppol data that ZUGFeRD does not carry (seller/buyer endpoint, buyer reference). It is only filled from explicit settings and only where the UBL or CII lacks it - see the table in `README.md`.
- `PeppolBisBillingValidator` takes the VESIDs from a dated class (`PeppolValidation2026_11`) and resolves them with the `LATEST_ACTIVE` pseudo version. When phive-rules-peppol ships a newer release class, switch to it, or resolve the "latest-active" pseudo version without referencing a dated class.
- The library depends only on `kaltblut-core`, which has no PDF/A-3 validator (only an INFORMATION finding). `kaltblut-verapdf` provides it via ServiceLoader; the CLI includes it and the shade plugin needs `ServicesResourceTransformer` for that.

## Runtime version

The library version is available at runtime via `com.helger.zugferd2peppol.CZugferdToPeppolBisVersion.BUILD_VERSION` (and `BUILD_TIMESTAMP`), read via ph-commons `BuildVersionInfo` from `zugferd-to-peppol-bis-lib/src/main/resources/zugferd-to-peppol-bis-version.properties`, which Maven filters (`${project.version}`, `${maven.build.timestamp}`). The `zugferd-to-peppol-bis-lib` POM filters `*.properties` resources only - do not add other `.properties` files there containing `${...}` that must stay literal.

## Docker

- `zugferd-to-peppol-bis-cli/Dockerfile` (Temurin 25 JRE, `WORKDIR /data`) always downloads `zugferd-to-peppol-bis-cli-<VERSION>-shaded.jar` from the GitHub release `zugferd-to-peppol-bis-parent-pom-<VERSION>`, never from `target/`. Image `phelger/zugferd-to-peppol-bis`, built and pushed manually with `docker/build-all.sh [version]` (amd64 + arm64); the default version is a constant in the script - bump it on release. No CI.
- The image build has a training run for the JDK 25 AOT cache (`-XX:AOTCacheOutput`, used via `-XX:AOTCache` in the `ENTRYPOINT`); its JVM options must stay identical to those of the `ENTRYPOINT`. It converts `XRECHNUNG_Einfach.pdf` downloaded from the kaltblut tag `kaltblut-parent-pom-1.0.0` and must end with exit code 0, otherwise the image build fails.
- The training run file `XRECHNUNG_Einfach.pdf` is XRechnung 2.1 (REMOVED from the code list), so it still takes the UBL path.

## Tests

- There are no test files in this repo: inputs come from the `kaltblut-testfiles` jar and are generated on the fly with phlox (`ZugferdToPeppolPhloxIntegrationTest`).
- Tests run the real Peppol validation (UBL) or ZUGFeRD / XRechnung validation (kept CII) and tolerate specific rule IDs via allow-lists. Tests of the UBL mapping use `setForceUBLConversion (true)`, because the EN 16931 samples are kept as CII by default. On a new Peppol failure, fix the conversion first; extend an allow-list only for data the source invoice genuinely lacks, and state why in a comment.

## Release notes

- No wiki checkout exists, so "News and noteworthy" lives in `README.md`.
