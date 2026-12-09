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

/**
 * The syntax of the XML created by {@link ZugferdToPeppolConverter}.
 *
 * @author Philip Helger
 */
public enum EOutputSyntax
{
  /** The CII was converted to a Peppol BIS Billing 3 UBL Invoice or Credit Note */
  UBL,
  /**
   * The CII is part of the Peppol code list of document types and was kept as is (only enriched with
   * the PDF and the configured data)
   */
  CII
}
