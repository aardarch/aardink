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
package com.aardarch.aardink.languages

import com.aardarch.aardink.core.CommentSyntax
import com.aardarch.aardink.core.NoOpFoldingProvider
import com.aardarch.aardink.core.PlainTextTokenizer
import com.aardarch.aardink.languages.builtin.BraceFoldingProvider
import com.aardarch.aardink.languages.builtin.CssTokenizer
import com.aardarch.aardink.languages.builtin.HtmlLanguageService
import com.aardarch.aardink.languages.builtin.HtmlTokenizer
import com.aardarch.aardink.languages.builtin.JsonLanguageService
import com.aardarch.aardink.languages.builtin.JsonTokenizer
import com.aardarch.aardink.languages.builtin.KotlinLanguageService
import com.aardarch.aardink.languages.builtin.KotlinTokenizer
import com.aardarch.aardink.languages.builtin.MarkdownFoldingProvider
import com.aardarch.aardink.languages.builtin.MarkdownTokenizer
import com.aardarch.aardink.languages.builtin.TagFoldingProvider
import com.aardarch.aardink.languages.builtin.TomlFoldingProvider
import com.aardarch.aardink.languages.builtin.TomlLanguageService
import com.aardarch.aardink.languages.builtin.TomlTokenizer
import com.aardarch.aardink.languages.builtin.TypeScriptTokenizer
import com.aardarch.aardink.languages.builtin.XmlLanguageService
import com.aardarch.aardink.languages.builtin.XmlTokenizer
import com.aardarch.aardink.languages.internal.css.CssLanguageService
import com.aardarch.aardink.languages.internal.css.StyleSheetColorService
import com.aardarch.aardink.languages.internal.folding.DiffFoldingProvider
import com.aardarch.aardink.languages.internal.grammar.CSS_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.C_LIKE_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.DIFF_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.DIFF_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.DOCKERFILE_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.DOCKERFILE_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.GROOVY_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.INI_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.INI_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.JAVA_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.LESS_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.MARKDOWN_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.PROPERTIES_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.PROPERTIES_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.PYTHON_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.PYTHON_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.SCSS_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.SHELL_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.SHELL_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.SQL_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.SQL_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.STYLE_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.TYPESCRIPT_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.YAML_CONFIGURATION
import com.aardarch.aardink.languages.internal.grammar.YAML_GRAMMAR
import com.aardarch.aardink.languages.internal.grammar.grammarLanguage
import com.aardarch.aardink.languages.internal.grammar.lazyConfiguredService
import com.aardarch.aardink.languages.internal.markdown.MarkdownLanguageService

/**
 * Pre-built [LanguageDefinition] instances shipped with `:languages`.
 *
 * Use [LanguageRegistry.withBuiltIns] for a registry pre-populated with all of these, or
 * reference individual entries to wire one language directly into a [com.aardarch.aardink.core.CodeEditorState].
 *
 * From [Yaml] on, a language is a grammar written as data, with a language configuration for what
 * typing does (closing pairs, indentation on Enter); neither is read until the language is first
 * used.
 */
public object BuiltInLanguages {

    public val Kotlin: LanguageDefinition = LanguageDefinition(
        id = "kotlin",
        displayName = "Kotlin",
        fileExtensions = listOf("kt", "kts"),
        tokenizer = KotlinTokenizer,
        foldingProvider = BraceFoldingProvider(supportsTripleQuoted = true).withRegionMarkers(FoldingRegionMarkers.LineComment),
        languageService = KotlinLanguageService,
    )

    public val TypeScript: LanguageDefinition = LanguageDefinition(
        id = "typescript",
        displayName = "TypeScript",
        fileExtensions = listOf("ts", "tsx", "js", "jsx", "mjs", "cjs"),
        tokenizer = TypeScriptTokenizer,
        foldingProvider = BraceFoldingProvider(supportsTripleQuoted = false).withRegionMarkers(FoldingRegionMarkers.LineComment),
        languageService = lazyConfiguredService(TYPESCRIPT_CONFIGURATION, TypeScriptTokenizer.commentSyntax),
    )

    public val Json: LanguageDefinition = LanguageDefinition(
        id = "json",
        displayName = "JSON",
        fileExtensions = listOf("json", "jsonc"),
        tokenizer = JsonTokenizer,
        foldingProvider = BraceFoldingProvider(
            supportsLineComments = false,
            supportsBlockComments = false,
            supportsSingleQuoted = false,
        ),
        languageService = JsonLanguageService,
    )

    public val Toml: LanguageDefinition = LanguageDefinition(
        id = "toml",
        displayName = "TOML",
        fileExtensions = listOf("toml"),
        tokenizer = TomlTokenizer,
        foldingProvider = TomlFoldingProvider.withRegionMarkers(FoldingRegionMarkers.HashComment),
        languageService = TomlLanguageService,
    )

    public val Xml: LanguageDefinition = LanguageDefinition(
        id = "xml",
        displayName = "XML",
        fileExtensions = listOf("xml", "xsd", "xsl", "svg"),
        tokenizer = XmlTokenizer,
        foldingProvider = TagFoldingProvider(htmlMode = false).withRegionMarkers(FoldingRegionMarkers.XmlComment),
        languageService = XmlLanguageService,
    )

    public val Html: LanguageDefinition = LanguageDefinition(
        id = "html",
        displayName = "HTML",
        fileExtensions = listOf("html", "htm"),
        tokenizer = HtmlTokenizer,
        foldingProvider = TagFoldingProvider(htmlMode = true).withRegionMarkers(FoldingRegionMarkers.XmlComment),
        languageService = HtmlLanguageService,
    )

    public val Css: LanguageDefinition = LanguageDefinition(
        id = "css",
        displayName = "CSS",
        fileExtensions = listOf("css"),
        tokenizer = CssTokenizer,
        foldingProvider = BraceFoldingProvider(
            supportsLineComments = false,
            supportsSingleQuoted = true,
        ).withRegionMarkers(FoldingRegionMarkers.BlockComment),
        languageService = lazyConfiguredService(CSS_CONFIGURATION, CssTokenizer.commentSyntax, CssLanguageService),
    )

    public val Markdown: LanguageDefinition = LanguageDefinition(
        id = "markdown",
        displayName = "Markdown",
        fileExtensions = listOf("md", "markdown"),
        tokenizer = MarkdownTokenizer,
        foldingProvider = MarkdownFoldingProvider.withRegionMarkers(FoldingRegionMarkers.XmlComment),
        languageService = lazyConfiguredService(MARKDOWN_CONFIGURATION, MarkdownTokenizer.commentSyntax, MarkdownLanguageService),
    )

    public val Yaml: LanguageDefinition = grammarLanguage(
        id = "yaml",
        displayName = "YAML",
        fileExtensions = listOf("yaml", "yml"),
        grammar = YAML_GRAMMAR,
        configuration = YAML_CONFIGURATION,
        comments = HASH_COMMENTS,
        folding = IndentationFoldingProvider(tabSize = 2).withRegionMarkers(FoldingRegionMarkers.HashComment),
        toolbar = listOf(':', '-', '"', '\'', '#', '[', ']', '{', '}', '|', '>'),
    )

    /** Java's `.properties` files. */
    public val Properties: LanguageDefinition = grammarLanguage(
        id = "properties",
        displayName = "Properties",
        fileExtensions = listOf("properties"),
        grammar = PROPERTIES_GRAMMAR,
        configuration = PROPERTIES_CONFIGURATION,
        comments = HASH_COMMENTS,
        folding = NoOpFoldingProvider,
        toolbar = listOf('=', ':', '.', '#', '\\', '$', '{', '}'),
    )

    public val Ini: LanguageDefinition = grammarLanguage(
        id = "ini",
        displayName = "INI",
        fileExtensions = listOf("ini", "cfg", "editorconfig"),
        grammar = INI_GRAMMAR,
        configuration = INI_CONFIGURATION,
        comments = CommentSyntax(line = ";"),
        folding = TomlFoldingProvider,
        toolbar = listOf('[', ']', '=', ';', '"', '.'),
        fileNames = listOf(".gitconfig", ".gitmodules"),
    )

    /** POSIX shell and Bash. */
    public val Shell: LanguageDefinition = grammarLanguage(
        id = "shell",
        displayName = "Shell Script",
        fileExtensions = listOf("sh", "bash", "zsh", "ksh"),
        grammar = SHELL_GRAMMAR,
        configuration = SHELL_CONFIGURATION,
        comments = HASH_COMMENTS,
        folding = IndentationFoldingProvider().withRegionMarkers(FoldingRegionMarkers.HashComment),
        toolbar = listOf('$', '{', '}', '(', ')', '"', '\'', '|', '&', ';', '-', '/'),
        fileNames = listOf(".bashrc", ".bash_profile", ".bash_aliases", ".bash_logout", ".profile", ".zshrc", ".zprofile", ".zshenv"),
    )

    public val Python: LanguageDefinition = grammarLanguage(
        id = "python",
        displayName = "Python",
        fileExtensions = listOf("py", "pyi", "pyw"),
        grammar = PYTHON_GRAMMAR,
        configuration = PYTHON_CONFIGURATION,
        comments = HASH_COMMENTS,
        folding = IndentationFoldingProvider().withRegionMarkers(FoldingRegionMarkers.HashComment),
        toolbar = listOf(':', '(', ')', '[', ']', '{', '}', '"', '\'', '.', '=', '_'),
    )

    public val Sql: LanguageDefinition = grammarLanguage(
        id = "sql",
        displayName = "SQL",
        fileExtensions = listOf("sql"),
        grammar = SQL_GRAMMAR,
        configuration = SQL_CONFIGURATION,
        comments = CommentSyntax(line = "--", blockStart = "/*", blockEnd = "*/"),
        folding = IndentationFoldingProvider().withRegionMarkers(
            FoldingRegionMarkers(Regex("""^\s*--\s*#?region\b"""), Regex("""^\s*--\s*#?endregion\b""")),
        ),
        toolbar = listOf('(', ')', '\'', ',', ';', '*', '=', '.', '<', '>'),
    )

    public val Java: LanguageDefinition = grammarLanguage(
        id = "java",
        displayName = "Java",
        fileExtensions = listOf("java"),
        grammar = JAVA_GRAMMAR,
        configuration = C_LIKE_CONFIGURATION,
        comments = C_COMMENTS,
        folding = BraceFoldingProvider(supportsTripleQuoted = true).withRegionMarkers(FoldingRegionMarkers.LineComment),
        toolbar = listOf('{', '}', '(', ')', ';', '"', '.', '<', '>', '=', '@'),
    )

    /** Groovy, and so Gradle's `.gradle` build scripts and Jenkinsfiles. */
    public val Groovy: LanguageDefinition = grammarLanguage(
        id = "groovy",
        displayName = "Groovy",
        fileExtensions = listOf("groovy", "gradle", "gvy", "gy", "gsh"),
        grammar = GROOVY_GRAMMAR,
        configuration = C_LIKE_CONFIGURATION,
        comments = C_COMMENTS,
        folding = BraceFoldingProvider(supportsTripleQuoted = true).withRegionMarkers(FoldingRegionMarkers.LineComment),
        toolbar = listOf('{', '}', '(', ')', '"', '\'', '.', '$', '=', '[', ']', '-', '>'),
        fileNames = listOf("Jenkinsfile"),
    )

    /** Dockerfiles and Containerfiles, by name (`Dockerfile`, `Dockerfile.dev`) or as `.dockerfile`. */
    public val Dockerfile: LanguageDefinition = grammarLanguage(
        id = "dockerfile",
        displayName = "Dockerfile",
        fileExtensions = listOf("dockerfile"),
        grammar = DOCKERFILE_GRAMMAR,
        configuration = DOCKERFILE_CONFIGURATION,
        comments = HASH_COMMENTS,
        folding = IndentationFoldingProvider().withRegionMarkers(FoldingRegionMarkers.HashComment),
        toolbar = listOf('$', '{', '}', '[', ']', '"', '=', '-', '\\', '&', '/', ':'),
        fileNames = listOf("Dockerfile", "Dockerfile.*", "Containerfile", "Containerfile.*"),
    )

    /** Unified diffs and patches: each file and each hunk folds. */
    public val Diff: LanguageDefinition = grammarLanguage(
        id = "diff",
        displayName = "Diff",
        fileExtensions = listOf("diff", "patch"),
        grammar = DIFF_GRAMMAR,
        configuration = DIFF_CONFIGURATION,
        comments = null,
        folding = DiffFoldingProvider,
        toolbar = listOf('+', '-', '@', '\\'),
    )

    /** SCSS, with CSS's colour swatches. */
    public val Scss: LanguageDefinition = grammarLanguage(
        id = "scss",
        displayName = "SCSS",
        fileExtensions = listOf("scss"),
        grammar = SCSS_GRAMMAR,
        configuration = STYLE_CONFIGURATION,
        comments = C_COMMENTS,
        folding = BraceFoldingProvider(supportsSingleQuoted = true).withRegionMarkers(FoldingRegionMarkers.LineComment),
        toolbar = listOf('{', '}', ':', ';', '$', '.', '&', '#', '(', ')', '@', '%'),
        service = StyleSheetColorService,
    )

    /** LESS, with CSS's colour swatches. */
    public val Less: LanguageDefinition = grammarLanguage(
        id = "less",
        displayName = "LESS",
        fileExtensions = listOf("less"),
        grammar = LESS_GRAMMAR,
        configuration = STYLE_CONFIGURATION,
        comments = C_COMMENTS,
        folding = BraceFoldingProvider(supportsSingleQuoted = true).withRegionMarkers(FoldingRegionMarkers.LineComment),
        toolbar = listOf('{', '}', ':', ';', '@', '.', '&', '#', '(', ')', '~', '%'),
        service = StyleSheetColorService,
    )

    public val PlainText: LanguageDefinition = LanguageDefinition(
        id = "plaintext",
        displayName = "Plain Text",
        fileExtensions = listOf("txt"),
        tokenizer = PlainTextTokenizer,
        foldingProvider = NoOpFoldingProvider,
        keyboardToolbarChars = emptyList(),
    )

    /** All built-in definitions, in display order suitable for a UI list. */
    public val all: List<LanguageDefinition> = listOf(
        Kotlin,
        TypeScript,
        Json,
        Toml,
        Xml,
        Html,
        Css,
        Markdown,
        Yaml,
        Properties,
        Ini,
        Shell,
        Python,
        Sql,
        Java,
        Groovy,
        Dockerfile,
        Diff,
        Scss,
        Less,
        PlainText,
    )
}

private val HASH_COMMENTS = CommentSyntax(line = "#")

private val C_COMMENTS = CommentSyntax(line = "//", blockStart = "/*", blockEnd = "*/")
