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

import com.helger.annotation.concurrent.Immutable;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.diagnostics.error.list.ErrorList;
import com.helger.kaltblut.core.validate.HybridValidationResult;
import com.helger.phive.api.result.ValidationResultList;

/**
 * The result of {@link ZugferdToPeppolConverter#convert(com.helger.kaltblut.core.source.IHybridSource)}.
 *
 * @author Philip Helger
 */
@Immutable
public final class ZugferdToPeppolResult
{
  private final HybridValidationResult m_aHybridResult;
  private final String m_sRejectionReason;
  private final ErrorList m_aConversionErrors;
  private final EOutputSyntax m_eOutputSyntax;
  private final byte [] m_aXML;
  private final boolean m_bCreditNote;
  private final ValidationResultList m_aPeppolResult;

  /**
   * Constructor for a UBL result.
   *
   * @param aHybridResult
   *        The kaltblut validation result. May not be <code>null</code>.
   * @param sRejectionReason
   *        The reason why the document was rejected. May be <code>null</code>.
   * @param aConversionErrors
   *        The conversion errors. May not be <code>null</code>.
   * @param aUBLXML
   *        The created UBL XML. May be <code>null</code>.
   * @param bCreditNote
   *        <code>true</code> if the UBL is a Credit Note.
   * @param aPeppolResult
   *        The Peppol validation result. May be <code>null</code>.
   * @deprecated Use the constructor with the {@link EOutputSyntax} instead
   */
  @Deprecated (forRemoval = true, since = "1.0.1")
  public ZugferdToPeppolResult (@NonNull final HybridValidationResult aHybridResult,
                                @Nullable final String sRejectionReason,
                                @NonNull final ErrorList aConversionErrors,
                                final byte @Nullable [] aUBLXML,
                                final boolean bCreditNote,
                                @Nullable final ValidationResultList aPeppolResult)
  {
    this (aHybridResult, sRejectionReason, aConversionErrors, EOutputSyntax.UBL, aUBLXML, bCreditNote, aPeppolResult);
  }

  /**
   * Constructor.
   *
   * @param aHybridResult
   *        The kaltblut validation result. May not be <code>null</code>.
   * @param sRejectionReason
   *        The reason why the document was rejected. May be <code>null</code>.
   * @param aConversionErrors
   *        The conversion errors. May not be <code>null</code>.
   * @param eOutputSyntax
   *        The syntax of the created XML. May not be <code>null</code>.
   * @param aXML
   *        The created XML. May be <code>null</code>.
   * @param bCreditNote
   *        <code>true</code> if the UBL is a Credit Note. Only relevant for UBL.
   * @param aValidationResult
   *        The validation result. May be <code>null</code>.
   * @since 1.0.1
   */
  public ZugferdToPeppolResult (@NonNull final HybridValidationResult aHybridResult,
                                @Nullable final String sRejectionReason,
                                @NonNull final ErrorList aConversionErrors,
                                @NonNull final EOutputSyntax eOutputSyntax,
                                final byte @Nullable [] aXML,
                                final boolean bCreditNote,
                                @Nullable final ValidationResultList aValidationResult)
  {
    ValueEnforcer.notNull (aHybridResult, "HybridResult");
    ValueEnforcer.notNull (aConversionErrors, "ConversionErrors");
    ValueEnforcer.notNull (eOutputSyntax, "OutputSyntax");
    m_aHybridResult = aHybridResult;
    m_sRejectionReason = sRejectionReason;
    m_aConversionErrors = aConversionErrors;
    m_eOutputSyntax = eOutputSyntax;
    m_aXML = aXML;
    m_bCreditNote = bCreditNote;
    m_aPeppolResult = aValidationResult;
  }

  /**
   * @return The kaltblut validation result of the incoming PDF. Never <code>null</code>.
   */
  @NonNull
  public HybridValidationResult getHybridResult ()
  {
    return m_aHybridResult;
  }

  /**
   * @return The reason why the document cannot be converted at all (e.g. unsupported profile) or
   *         <code>null</code> if it was not rejected.
   */
  @Nullable
  public String getRejectionReason ()
  {
    return m_sRejectionReason;
  }

  /**
   * @return The errors and warnings of the CII to UBL conversion. Never <code>null</code>.
   */
  @NonNull
  public ErrorList getConversionErrors ()
  {
    return m_aConversionErrors;
  }

  /**
   * @return The syntax of the created XML. Never <code>null</code>.
   * @since 1.0.1
   */
  @NonNull
  public EOutputSyntax getOutputSyntax ()
  {
    return m_eOutputSyntax;
  }

  /**
   * @return The created XML (UBL or CII - see {@link #getOutputSyntax()}) or <code>null</code> if
   *         none was created. If not <code>null</code> this may still be invalid - check
   *         {@link #isSuccess()}.
   * @since 1.0.1
   */
  public byte @Nullable [] getXML ()
  {
    return m_aXML;
  }

  /**
   * @return <code>true</code> if an XML (UBL or CII) was created.
   * @since 1.0.1
   */
  public boolean hasXML ()
  {
    return m_aXML != null;
  }

  /**
   * @return The created UBL XML or <code>null</code> if none was created or if the CII was kept as
   *         is. If not <code>null</code> this may still be invalid - check {@link #isSuccess()}.
   * @deprecated Use {@link #getXML()} and {@link #getOutputSyntax()} instead
   */
  @Deprecated (forRemoval = true, since = "1.0.1")
  public byte @Nullable [] getUBLXML ()
  {
    return m_eOutputSyntax == EOutputSyntax.UBL ? m_aXML : null;
  }

  /**
   * @return <code>true</code> if a UBL XML was created.
   * @deprecated Use {@link #hasXML()} and {@link #getOutputSyntax()} instead
   */
  @Deprecated (forRemoval = true, since = "1.0.1")
  public boolean hasUBLXML ()
  {
    return m_eOutputSyntax == EOutputSyntax.UBL && m_aXML != null;
  }

  /**
   * @return <code>true</code> if the created UBL is a Credit Note, <code>false</code> if it is an
   *         Invoice. Only meaningful if {@link #hasXML()} and the output syntax is
   *         {@link EOutputSyntax#UBL}.
   */
  public boolean isCreditNote ()
  {
    return m_bCreditNote;
  }

  /**
   * @return The validation result or <code>null</code> if no XML was created or validation was
   *         disabled. A UBL is validated against Peppol BIS Billing 3, a CII that was kept as is
   *         against the rules of its specification (ZUGFeRD or XRechnung).
   */
  @Nullable
  public ValidationResultList getPeppolResult ()
  {
    return m_aPeppolResult;
  }

  /**
   * @return <code>true</code> if the incoming PDF is valid, the conversion worked without errors
   *         and (if enabled) the result is valid according to the validation rules.
   */
  public boolean isSuccess ()
  {
    return m_sRejectionReason == null &&
           m_aHybridResult.isValid () &&
           m_aConversionErrors.containsNoError () &&
           m_aXML != null &&
           (m_aPeppolResult == null || m_aPeppolResult.containsNoError ());
  }
}
