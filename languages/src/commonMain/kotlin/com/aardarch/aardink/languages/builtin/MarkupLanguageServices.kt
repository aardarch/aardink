/*
 * Copyright 2026 Aardarch
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.aardarch.aardink.languages.builtin

import com.aardarch.aardink.languages.internal.xml.TagValidator

/** Strict XML well-formedness checker. */
public object XmlLanguageService : TagValidator(htmlMode = false, sourceLabel = "xml")

/** Lenient HTML checker — treats void elements (`br`, `img`, …) as self-closing. */
public object HtmlLanguageService : TagValidator(htmlMode = true, sourceLabel = "html")
