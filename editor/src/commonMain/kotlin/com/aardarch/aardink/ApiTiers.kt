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
package com.aardarch.aardink

/**
 * Marks a symbol that may change or go in any minor, with a line in that version's migration guide
 * and no deprecation before it. A host that uses one opts in, with
 * `@OptIn(ExperimentalAardinkApi::class)` or the compiler argument
 * `-opt-in=com.aardarch.aardink.ExperimentalAardinkApi`.
 *
 * Not for a symbol that is merely new: one is experimental when a planned version is known to
 * reshape it, or when nobody but its first user has tested its shape. Everything public with
 * neither this nor [InternalAardinkApi] is stable; `docs/API_STABILITY.md` says what that promises.
 */
@RequiresOptIn(
    message = "This Aardink API is experimental: it may change or go in any minor version.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.CONSTRUCTOR,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.TYPEALIAS,
)
@MustBeDocumented
public annotation class ExperimentalAardinkApi

/**
 * Marks a symbol that is public only so that another Aardink module, or the web's export template,
 * can reach it. It carries no promise at all, not even a line in the migration guide: a patch may
 * change it. Do not use it from a host.
 */
@RequiresOptIn(
    message = "This is internal to Aardink's own modules: it may change or go in any version, without notice.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.CONSTRUCTOR,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.TYPEALIAS,
)
@MustBeDocumented
public annotation class InternalAardinkApi
