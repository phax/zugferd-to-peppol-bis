# zugferd-to-peppol-bis

<!-- ph-badge-start -->
[![Sonatype Central](https://maven-badges.sml.io/sonatype-central/com.helger.zugferd2peppol/zugferd-to-peppol-bis-parent-pom/badge.svg)](https://maven-badges.sml.io/sonatype-central/com.helger.zugferd2peppol/zugferd-to-peppol-bis-parent-pom/)
[![javadoc](https://javadoc.io/badge2/com.helger.zugferd2peppol/zugferd-to-peppol-bis-lib/javadoc.svg)](https://javadoc.io/doc/com.helger.zugferd2peppol/zugferd-to-peppol-bis-lib)

> If this project saved you some time or made your day a little easier, a star would mean a lot — it helps others find it too.
<!-- ph-badge-end -->

Converts a valid **ZUGFeRD / Factur-X** hybrid invoice (PDF/A-3 with embedded CII XML) to a **Peppol BIS Billing 3** UBL invoice or credit note.
The original PDF is embedded as base64 into the UBL (BG-24 "Additional supporting documents", BT-125), so the XML is the one and only artefact to send via Peppol.

![Hybrid PDF with embedded CII XML is converted to a Peppol BIS Billing 3 UBL XML with the embedded PDF](docs/conversion.svg)

If the document type of the embedded CII (based on its Customization ID, BT-24) is already part of the Peppol code list - e.g. the ZUGFeRD / Factur-X profile `EN 16931` or XRechnung 3.0 CII - the CII is not mapped to UBL by default, but sent as it is, with the PDF embedded into the CII.
The mapping to UBL can be forced (`--force-ubl`, `setForceUBLConversion (true)`).

![Hybrid PDF with embedded CII XML whose Customization ID is part of the Peppol code list stays a CII XML with the embedded PDF](docs/conversion-cii.svg)

For the opposite direction - a Peppol BIS Billing 3 UBL to a ZUGFeRD / Factur-X hybrid invoice with the profile XRECHNUNG - see [peppol-bis-to-zugferd](https://github.com/phax/peppol-bis-to-zugferd).

It glues together existing projects:

| Step | Project | Purpose |
| ---- | ------- | ------- |
| 1 | [kaltblut](https://github.com/phax/kaltblut) | Detect flavor and profile, validate the PDF carrier rules (incl. PDF/A-3 via veraPDF) and extract the embedded XML |
| 2 | [ddd](https://github.com/phax/ddd) and [peppol-commons](https://github.com/phax/peppol-commons) (`peppol-id`) | Determine the Customization ID of the CII and check if its document type is part of the Peppol code list |
| 3 | [en16931-cii2ubl](https://github.com/phax/en16931-cii2ubl) | Convert CII D16B to UBL 2.1 (unless the CII is kept) |
| 4 | [phive-rules](https://github.com/phax/phive-rules) | Validate a UBL against the Peppol BIS Billing 3 rules (`phive-rules-peppol`), a kept CII against the ZUGFeRD (`phive-rules-zugferd`) or XRechnung (`phive-rules-xrechnung`) rules |

## Modules

Requires Java 21 and Maven.

| Module | Content |
| ------ | ------- |
| `zugferd-to-peppol-bis-lib` | The library (`com.helger.zugferd2peppol`) |
| `zugferd-to-peppol-bis-cli` | The command line client based on picocli; produces the fat JAR `zugferd-to-peppol-bis-cli-full.jar` |

```shell
mvn clean install
java -jar zugferd-to-peppol-bis-cli/target/zugferd-to-peppol-bis-cli-full.jar --help
```

## What happens

1. The PDF is validated with kaltblut (`HybridValidator`).
   Any finding with severity ERROR stops the processing.
2. The profile is checked.
   Rejected are `MINIMUM` and `BASIC WL` (no invoice lines, not EN 16931 compliant), as well as everything from ZUGFeRD 1.0 (`COMFORT`, different CII syntax).
   Converted are `BASIC`, `EN 16931`, `EXTENDED` and `XRECHNUNG`.
3. Unless the mapping to UBL is forced, the Customization ID of the embedded CII is determined with DDD.
   If the resulting document type (`urn:un:unece:uncefact:data:standard:CrossIndustryInvoice:100::CrossIndustryInvoice##<Customization ID>::D16B`) is part of the Peppol code list (state active or deprecated), the CII is kept - see [Keeping the CII](#keeping-the-cii).
4. Otherwise the embedded CII D16B XML is converted to UBL 2.1 (Invoice or Credit Note, decided by the converter).
5. The following values are set, independent of what the CII contained:
   * BT-24 CustomizationID: `urn:cen.eu:en16931:2017#compliant#urn:fdc:peppol.eu:2017:poacc:billing:3.0`
   * BT-23 ProfileID: `urn:fdc:peppol.eu:2017:poacc:billing:01:1.0`
6. The PDF is added as `cac:AdditionalDocumentReference` with `cbc:EmbeddedDocumentBinaryObject` (`mimeCode="application/pdf"`, `filename` = file name of the PDF; the same value is used as the reference ID).
7. Optionally the seller and buyer endpoint IDs and a fallback buyer reference are set, but only if the UBL does not contain them (see below).
8. The result is validated against the currently active Peppol BIS Billing 3 rules via phive.

### Keeping the CII

The Peppol code list of document types is taken from `peppol-id` (code list version 9.8 with `peppol-commons` 13.4.1).
At the moment this applies to the Customization IDs of the ZUGFeRD / Factur-X profile `EN 16931` (`urn:cen.eu:en16931:2017`), XRechnung 3.0 (with and without extension), the deprecated XRechnung 2.2 and 2.3 and Peppol BIS Billing 3 CII.
The ZUGFeRD / Factur-X profiles `BASIC` and `EXTENDED` are not part of it and are always converted to UBL.

1. The PDF is added as `ram:AdditionalReferencedDocument` with type code `916` (BG-24) and `ram:AttachmentBinaryObject` (`mimeCode="application/pdf"`, `filename` = file name of the PDF; the same value is used as the `ram:IssuerAssignedID`).
2. Optionally the seller and buyer endpoint IDs (`ram:URIUniversalCommunication`) and a fallback buyer reference are set, but only if the CII does not contain them.
3. Peppol has no CII specific validation rules, so the result is validated against the rules of its specification:
   * Customization ID `urn:cen.eu:en16931:2017`: the latest active ZUGFeRD `EN 16931` rules (`phive-rules-zugferd`)
   * all others: the rules determined by DDD, e.g. XRechnung CII (`phive-rules-xrechnung`) or EN 16931 CII for Peppol BIS Billing 3 CII
4. If no such validation rules are available, the CII is converted to UBL instead.

The Peppol specific rules (e.g. seller and buyer electronic address) are therefore not checked for a kept CII.

### Data that ZUGFeRD does not contain

Peppol requires some information that ZUGFeRD simply does not carry.
The converter does not make up values - you need to provide them, otherwise the Peppol validation fails:

| Rule | Missing information | CLI option | Library setting |
| ---- | ------------------- | ---------- | --------------- |
| PEPPOL-EN16931-R020 | Seller electronic address (BT-34) | `--seller-endpoint scheme:id` | `setSellerEndpoint` |
| PEPPOL-EN16931-R010 | Buyer electronic address (BT-49) | `--buyer-endpoint scheme:id` | `setBuyerEndpoint` |
| PEPPOL-EN16931-R003 | Buyer reference (BT-10) or order reference (BT-13) | `--buyer-reference ref` | `setDefaultBuyerReference` |

Other problems of the source document (e.g. an invoice type code like `204` that Peppol does not allow, or missing payment means or seller contact for domestic German invoices) are reported by the Peppol validation and need to be fixed in the source.

## CLI

```shell
java -jar zugferd-to-peppol-bis-cli-full.jar \
     --seller-endpoint 0204:991-12345-67 \
     --buyer-endpoint 0204:991-76543-21 \
     --buyer-reference 04011000-12345-34 \
     -o out invoice1.pdf invoice2.pdf
```

For each `name.pdf` the file `name-ubl.xml` (or `name-cii.xml` if the CII was kept) is written to the output directory (default: the directory of the PDF), but only if everything is valid.
The exit code is `0` if all files succeeded, otherwise `1`.

| Option | Meaning |
| ------ | ------- |
| `-o`, `--output-dir` | Output directory |
| `-c`, `--country` | Country specific kaltblut carrier rules (default `OTHER`) |
| `--no-pdfa` | Skip the PDF/A-3 validation |
| `--no-de-pdfa-downgrade` | Do not downgrade PDF/A findings for German invoices |
| `--seller-endpoint`, `--buyer-endpoint`, `--buyer-reference` | See above |
| `--force-ubl` | Always convert to UBL, even if the document type of the CII is part of the Peppol code list |
| `--no-peppol-validation` | Skip the validation of the result |
| `--force-output` | Write the UBL / CII even if the validation reports errors |

### Docker

`zugferd-to-peppol-bis-cli/Dockerfile` builds an image with the client (Eclipse Temurin 25 JRE); the arguments of `docker run`
after the image name are passed to the client. Mount the files to work on to `/data`, the working directory of the image:

```shell
docker run --rm -v "$PWD:/data" phelger/zugferd-to-peppol-bis \
       --seller-endpoint 0204:991-12345-67 \
       --buyer-endpoint 0204:991-76543-21 \
       -o out invoice.pdf
```

Only files below the mounted folder are visible. The exit code of the client is the exit code of `docker run`.

`docker/build-all.sh [version]` (run from `docker/`) builds the image `phelger/zugferd-to-peppol-bis` of a released version for linux/amd64 and
linux/arm64 and pushes it, tagged `<version>` and `latest`; without the parameter, the version set in the script is used.
The `Dockerfile` (build argument `VERSION`, required) always downloads `zugferd-to-peppol-bis-cli-<version>-shaded.jar` from the GitHub
release of the tag `zugferd-to-peppol-bis-parent-pom-<version>`. A local build is never used, so that no local files end up in the image.
Pushing needs a `docker login` first. The image contains an AOT cache of JDK 25 (classes loaded and linked ahead of time), created when the image is built
by a training run (the conversion of a ZUGFeRD test file of kaltblut) - every run starts considerably faster.

## Library

```java
final ZugferdToPeppolSettings aSettings = new ZugferdToPeppolSettings ().setSellerEndpoint ("0204", "991-12345-67")
                                                                        .setBuyerEndpoint ("0204", "991-76543-21")
                                                                        .setDefaultBuyerReference ("04011000-12345-34");
final ZugferdToPeppolResult aResult = new ZugferdToPeppolConverter (aSettings).convert (HybridSource.fromFile (new File ("invoice.pdf")));
if (aResult.isSuccess ())
{
  // aResult.getOutputSyntax () is UBL or CII
  Files.write (Path.of ("invoice.xml"), aResult.getXML ());
}
else
{
  // aResult.getHybridResult ()      - kaltblut findings
  // aResult.getRejectionReason ()   - unsupported profile etc.
  // aResult.getConversionErrors ()  - CII to UBL problems
  // aResult.getPeppolResult ()      - Peppol BIS Billing validation (UBL) or ZUGFeRD / XRechnung validation (CII)
}
```

The library depends on `kaltblut-core` only, which has no PDF/A-3 validator built in.
Add `com.helger.kaltblut:kaltblut-verapdf` to your classpath to get the PDF/A-3 check; otherwise kaltblut only records an INFORMATION finding.
The CLI already includes it.

## Limitations

* Only CII D16B (EN 16931:2017) is supported, because that is what all ZUGFeRD 2.x / Factur-X versions use and what Peppol BIS Billing 3 is based on.
* Only the XML is validated against the business rules; the PDF content itself is not compared with the XML.
* The PDF is embedded as-is. Mind the size limits of your Peppol Access Point.

# News and noteworthy

v2.0.0 - work in progress
* Requires Java 21 as the minimum
* Requires at least ph-commons 12.9.2
* Updated to ddd 1.0.0, phive 13.0.2 and phive-rules 5.1.3
* The Peppol BIS Billing validation now uses the VESIDs of the Peppol November 2026 release (`PeppolValidation2026_11`)
* Added the new class `CZugferdToPeppolBisVersion` in `zugferd-to-peppol-bis-lib` with the constants `BUILD_VERSION` and `BUILD_TIMESTAMP`, read from the build-time generated `zugferd-to-peppol-bis-version.properties`

v1.0.1 - 2026-12-09
* Added a Docker image `phelger/zugferd-to-peppol-bis` of the command line client (`zugferd-to-peppol-bis-cli/Dockerfile`, `docker/build-all.sh`)
* A CII whose document type (Customization ID) is part of the Peppol code list is no longer converted to UBL by default, but kept as CII with the PDF embedded and validated with the ZUGFeRD or XRechnung rules
  This changes the default output for the ZUGFeRD / Factur-X profile `EN 16931` and XRechnung 3.0 to CII
* Added `ZugferdToPeppolSettings.setForceUBLConversion` and the CLI option `--force-ubl` to always convert to UBL
* Added `ZugferdToPeppolResult.getOutputSyntax ()`, `getXML ()` and `hasXML ()`; `getUBLXML ()` and `hasUBLXML ()` are deprecated and only return the UBL
* The CLI writes `name-cii.xml` if the CII is kept
* Added dependencies on `ddd`, `peppol-id`, `phive-rules-zugferd` and `phive-rules-xrechnung`

v1.0.0 - 2026-11-04
* Initial version
  Contains a library and a command line client

# My courtesy

[![Donate](https://img.shields.io/badge/Donate-PayPal-blue.svg)](https://www.paypal.me/philiphelger)

---

My personal [Coding Styleguide](https://github.com/phax/meta/blob/master/CodingStyleguide.md) |
It is appreciated if you star the GitHub project if you like it.