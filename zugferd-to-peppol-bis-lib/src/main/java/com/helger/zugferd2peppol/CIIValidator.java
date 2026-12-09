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

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.string.StringHelper;
import com.helger.diver.api.coord.DVRCoordinate;
import com.helger.phive.api.config.PhivePseudoVersionRegistrarSPIImpl;
import com.helger.phive.api.execute.ValidationExecutionManager;
import com.helger.phive.api.executorset.IValidationExecutorSet;
import com.helger.phive.api.executorset.ValidationExecutorSetRegistry;
import com.helger.phive.api.result.ValidationResultList;
import com.helger.phive.api.validity.IValidityDeterminator;
import com.helger.phive.en16931.EN16931Validation;
import com.helger.phive.xml.source.IValidationSourceXML;
import com.helger.phive.xml.source.ValidationSourceXML;
import com.helger.phive.xrechnung.XRechnungValidation;
import com.helger.phive.zugferd.ZugferdValidation;
import com.helger.xml.serialize.read.DOMReader;

/**
 * Validates a CII D16B invoice that is sent via Peppol as it is (without the conversion to UBL).
 * Peppol has no CII specific validation rules, so the rules of the respective specification are
 * used (via phive-rules-zugferd and phive-rules-xrechnung).
 *
 * @author Philip Helger
 */
@Immutable
public final class CIIValidator
{
  /** The Customization ID of the EN 16931 profile of ZUGFeRD / Factur-X */
  public static final String CUSTOMIZATION_ID_EN16931 = "urn:cen.eu:en16931:2017";

  private static final Logger LOGGER = LoggerFactory.getLogger (CIIValidator.class);

  private static final ValidationExecutorSetRegistry <IValidationSourceXML> REGISTRY = new ValidationExecutorSetRegistry <> ();
  static
  {
    // The EN 16931 rules are a prerequisite of the others
    EN16931Validation.initEN16931 (REGISTRY);
    ZugferdValidation.initZugferd (REGISTRY);
    XRechnungValidation.initXRechnung (REGISTRY);
  }

  private CIIValidator ()
  {}

  /**
   * Get the validation rules to use for a CII D16B invoice.
   *
   * @param sCustomizationID
   *        The Customization ID (BT-24) of the CII. May be <code>null</code>.
   * @param sDDDVESID
   *        The VESID determined by DDD. May be <code>null</code>.
   * @return <code>null</code> if no matching validation rules are available.
   */
  @Nullable
  public static IValidationExecutorSet <IValidationSourceXML> getValidationExecutorSet (@Nullable final String sCustomizationID,
                                                                                        @Nullable final String sDDDVESID)
  {
    final DVRCoordinate aVESID;
    if (CUSTOMIZATION_ID_EN16931.equals (sCustomizationID))
    {
      // Use the ZUGFeRD rules for the EN 16931 profile instead of the pure EN 16931 rules
      aVESID = ZugferdValidation.VID_ZUGFERD_2_5_2_EN16931.getWithVersion (PhivePseudoVersionRegistrarSPIImpl.LATEST_ACTIVE);
    }
    else
      aVESID = StringHelper.isEmpty (sDDDVESID) ? null : DVRCoordinate.parseOrNull (sDDDVESID);
    return aVESID == null ? null : REGISTRY.getOfID (aVESID);
  }

  /**
   * Validate the provided CII XML.
   *
   * @param aVES
   *        The validation rules to use, as returned by
   *        {@link #getValidationExecutorSet(String, String)}. May not be <code>null</code>.
   * @param aCIIXML
   *        The CII XML bytes. May not be <code>null</code>.
   * @return The validation result list. Never <code>null</code>.
   */
  @NonNull
  public static ValidationResultList validate (@NonNull final IValidationExecutorSet <IValidationSourceXML> aVES,
                                               final byte @NonNull [] aCIIXML)
  {
    ValueEnforcer.notNull (aVES, "VES");
    ValueEnforcer.notNull (aCIIXML, "CIIXML");

    if (LOGGER.isDebugEnabled ())
      LOGGER.debug ("Validating against " + aVES.getDisplayName ());

    final Document aDoc = DOMReader.readXMLDOM (aCIIXML);
    if (aDoc == null)
      throw new IllegalArgumentException ("The provided CII XML is not well-formed");

    return ValidationExecutionManager.executeValidation (IValidityDeterminator.createDefault (),
                                                         aVES,
                                                         ValidationSourceXML.create ("cii.xml", aDoc));
  }
}
