package com.machiav3lli.fdroid.data.index.v2

import android.content.Context
import com.fasterxml.jackson.core.JsonFactory
import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.core.JsonToken
import com.machiav3lli.fdroid.data.content.Cache
import com.machiav3lli.fdroid.data.database.entity.IndexProduct
import com.machiav3lli.fdroid.data.database.entity.Release
import com.machiav3lli.fdroid.utils.LocaleChooser.LocaleConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

class IndexV2Parser(
    private val repositoryId: Long,
    private val callback: Callback,
    private val localesCallback: LocalesCallback,
) {
    fun parse(inputStream: InputStream) {
        val tempFile = File.createTempFile("index_v2_", ".json")
        try {
            inputStream.copyTo(tempFile.outputStream())
            val locales = localesCallback.getLocaleConfig()
            val repo = readRepo(tempFile)
            if (repo != null) {
                with(repo) {
                    callback.onRepository(
                        mirrors = listOf(address).plus(mirrors.map { it.url }).distinct(),
                        name = name.findLocalized(locales, ""),
                        description = description.findLocalized(locales, ""),
                        version = 1,
                        timestamp = timestamp,
                        categories = categories,
                        antiFeatures = antiFeatures,
                        webBaseUrl = webBaseUrl,
                    )
                }
            }
            readPackages(tempFile, locales)
        } catch (e: Exception) {
            throw ParsingException("Error parsing index", e)
        } finally {
            tempFile.delete()
        }
    }

    private fun readRepo(file: File): IndexV2.Repo? {
        file.inputStream().use { input ->
            JsonFactory().createParser(input).use { parser ->
                expectStartObject(parser)
                while (parser.nextToken() == JsonToken.FIELD_NAME) {
                    val name = parser.currentName()
                    parser.nextToken()
                    if (name == "repo") {
                        val bytes = copyValue(parser)
                        return json.decodeFromString<IndexV2.Repo>(bytes.decodeToString())
                    } else {
                        parser.skipChildren()
                    }
                }
            }
        }
        return null
    }

    private fun readPackages(file: File, locales: LocaleConfig) {
        file.inputStream().use { input ->
            JsonFactory().createParser(input).use { parser ->
                expectStartObject(parser)
                while (parser.nextToken() == JsonToken.FIELD_NAME) {
                    val name = parser.currentName()
                    parser.nextToken()
                    if (name == "packages" && parser.currentToken == JsonToken.START_OBJECT) {
                        while (parser.nextToken() == JsonToken.FIELD_NAME) {
                            val packageName = parser.currentName()
                            parser.nextToken()
                            if (parser.currentToken == JsonToken.START_OBJECT) {
                                val bytes = copyValue(parser)
                                val pkg = json.decodeFromString<IndexV2.Package>(bytes.decodeToString())
                                callback.onProduct(pkg.toProduct(repositoryId, packageName, locales))
                                callback.onReleases(
                                    packageName,
                                    pkg.versions.map { it.value.toRelease(repositoryId, packageName) },
                                )
                            } else {
                                parser.skipChildren()
                            }
                        }
                    } else {
                        parser.skipChildren()
                    }
                }
            }
        }
    }

    private fun expectStartObject(parser: JsonParser) {
        if (parser.nextToken() != JsonToken.START_OBJECT) {
            throw ParsingException("Index-V2 root must be an object")
        }
    }

    private fun copyValue(parser: JsonParser): ByteArray {
        val output = ByteArrayOutputStream()
        JsonFactory().createGenerator(output).use { generator ->
            generator.copyCurrentStructure(parser)
        }
        return output.toByteArray()
    }

    interface Callback {
        fun onRepository(
            mirrors: List<String>,
            name: String,
            description: String,
            version: Int,
            timestamp: Long,
            webBaseUrl: String?,
            categories: IdMap<IndexV2.Category>,
            antiFeatures: IdMap<IndexV2.AntiFeature>,
        )

        fun onProduct(product: IndexProduct)
        fun onReleases(packageName: String, releases: List<Release>)
    }

    interface LocalesCallback {
        fun getLocaleConfig(): LocaleConfig
    }

    class ParsingException(message: String, cause: Throwable? = null) : Exception(message, cause)
    class BaseParsingException : Throwable("Exception while parsing the base index")
    class DiffParsingException : Throwable("Exception while parsing the index diff")

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
        }

        /*
         * Checks if the index has been cached and is not empty or corrupted
         */
        fun hasCachedIndex(context: Context, repoId: Long): Boolean = runCatching {
            val cacheFile = Cache.getIndexV2File(context, repoId)
            cacheFile.exists() && cacheFile.length() > 0
        }.getOrDefault(false)
    }
}
