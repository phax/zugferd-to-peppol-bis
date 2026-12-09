/*
 * Copyright (C) 2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.zugferd2peppol;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.Test;

import com.helger.kaltblut.core.source.HybridSource;
import com.helger.kaltblut.testfiles.KaltblutTestFiles;

/**
 * Test class for class {@link ZugferdToPeppolConverter}.
 *
 * @author Philip Helger
 */
public final class ZugferdToPeppolConverterTest
{
  private static ZugferdToPeppolResult _convert (final String sPath, final boolean bForceUBL) throws IOException
  {
    final byte [] aPDF = KaltblutTestFiles.readBytes (sPath);
    assertNotNull (sPath, aPDF);
    final ZugferdToPeppolSettings aSettings = new ZugferdToPeppolSettings ().setSellerEndpoint ("0204", "991-12345-67")
                                                                           .setBuyerEndpoint ("0204", "991-76543-21")
                                                                           .setDefaultBuyerReference ("04011000-12345-34")
                                                                           .setForceUBLConversion (bForceUBL);
    final ZugferdToPeppolResult aResult = new ZugferdToPeppolConverter (aSettings).convert (HybridSource.fromBytes (aPDF));
    if (aResult.getPeppolResult () != null)
      aResult.getPeppolResult ().forEachFlattened (x -> System.out.println (sPath + ": " + x.getAsString (java.util.Locale.ROOT)));
    return aResult;
  }

  private static void _assertSuccess (final String sPath,
                                      final boolean bForceUBL,
                                      final EOutputSyntax eExpectedSyntax,
                                      final String... aAllowedErrorIDs) throws IOException
  {
    final ZugferdToPeppolResult aResult = _convert (sPath, bForceUBL);
    assertNull (aResult.getRejectionReason ());
    assertTrue (aResult.getHybridResult ().toString (), aResult.getHybridResult ().isValid ());
    assertTrue (aResult.getConversionErrors ().toString (), aResult.getConversionErrors ().containsNoError ());
    assertTrue (aResult.hasXML ());
    assertEquals (eExpectedSyntax, aResult.getOutputSyntax ());
    if (aAllowedErrorIDs.length == 0)
      assertTrue (aResult.isSuccess ());
    else
    {
      // Only errors that are caused by missing data in the source sample
      assertFalse (aResult.isSuccess ());
      aResult.getPeppolResult ().forEachFlattened (x -> {
        if (x.getErrorLevel ().isError ())
          assertTrue (x.getErrorID (), Arrays.asList (aAllowedErrorIDs).contains (x.getErrorID ()));
      });
    }

    final String sXML = new String (aResult.getXML (), StandardCharsets.UTF_8);
    if (eExpectedSyntax == EOutputSyntax.UBL)
    {
      assertTrue (sXML.contains (ZugferdToPeppolConverter.PEPPOL_BIS_BILLING_3_CUSTOMIZATION_ID));
      assertTrue (sXML.contains (ZugferdToPeppolConverter.PEPPOL_BIS_BILLING_3_PROFILE_ID));
      assertTrue (sXML.contains ("EmbeddedDocumentBinaryObject"));
    }
    else
    {
      assertTrue (sXML.contains ("CrossIndustryInvoice"));
      assertTrue (sXML.contains ("AttachmentBinaryObject"));
      assertTrue (sXML.contains ("991-12345-67"));
      assertTrue (sXML.contains ("991-76543-21"));
    }
  }

  @Test
  public void testEN16931 () throws IOException
  {
    // The sample lacks payment means and seller contact, which the German rules in Peppol demand
    _assertSuccess (KaltblutTestFiles.ZF_2_0_1_EN16931, true, EOutputSyntax.UBL, "DE-R-001", "DE-R-002");
    // The sample uses the invoice type code 204 which is not allowed in Peppol
    _assertSuccess (KaltblutTestFiles.ZF_2_1_EN16931_EMBEDDED, true, EOutputSyntax.UBL, "PEPPOL-EN16931-P0100");
  }

  @Test
  public void testEN16931KeepCII () throws IOException
  {
    // The EN 16931 Customization ID is part of the Peppol code list
    _assertSuccess (KaltblutTestFiles.ZF_2_0_1_EN16931, false, EOutputSyntax.CII);
    // The sample has a seller contact with both person name and department name
    _assertSuccess (KaltblutTestFiles.ZF_2_1_EN16931_EMBEDDED, false, EOutputSyntax.CII, "CII-SR-465");
  }

  @Test
  public void testXRechnung () throws IOException
  {
    _assertSuccess (KaltblutTestFiles.ZF_2_2_XRECHNUNG, true, EOutputSyntax.UBL);
    _assertSuccess (KaltblutTestFiles.ZF_2_2_XRECHNUNG, false, EOutputSyntax.UBL);
  }

  @Test
  public void testRejectedProfiles () throws IOException
  {
    for (final String s : Arrays.asList (KaltblutTestFiles.ZF_2_3_MINIMUM, KaltblutTestFiles.ZF_2_4_BASIC_WL))
    {
      final ZugferdToPeppolResult aResult = _convert (s, false);
      assertNotNull (s, aResult.getRejectionReason ());
      assertFalse (aResult.hasXML ());
      assertFalse (aResult.isSuccess ());
    }
  }
}
