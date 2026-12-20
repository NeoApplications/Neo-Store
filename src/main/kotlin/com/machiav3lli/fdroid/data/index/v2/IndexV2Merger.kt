package com.machiav3lli.fdroid.data.index.v2

import android.util.Log
import com.fasterxml.jackson.core.JsonFactory
import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.core.JsonToken
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.longOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile

/**
 * Merger for applying JSON Merge Patch (RFC 7386) to IndexV2 instances.
 *
 * The base index and diff are streamed so that only one package object is
 * materialized in memory at a time.
 */
class IndexV2Merger(private val baseFile: File) : AutoCloseable {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = true
    }
    private val factory = JsonFactory()

    @OptIn(ExperimentalSerializationApi::class)
    fun getCurrentIndex(): IndexV2? = json.decodeFromStream(baseFile.inputStream())

    fun processDiff(
        diffStream: InputStream,
    ): Boolean {
        val tempFile = File.createTempFile("merged_", ".json")
        val diffFile = File.createTempFile("diff_", ".json")

        try {
            diffStream.use { it.copyTo(diffFile.outputStream()) }
            val (hasChanged, timestamp) = merge(baseFile, diffFile, tempFile)

            if (hasChanged) {
                tempFile.copyTo(baseFile, overwrite = true)
                baseFile.setLastModified(timestamp)
            }

            Log.d("IndexV2Merger", "Merged a diff JSON into the base: $hasChanged")
            return hasChanged
        } finally {
            tempFile.delete()
            diffFile.delete()
        }
    }

    private sealed interface PackagesPatch {
        data object Absent : PackagesPatch
        data object Null : PackagesPatch
        data class Raw(val bytes: ByteArray) : PackagesPatch
        data object Entries : PackagesPatch
    }

    private data class PatchEntry(
        val isNull: Boolean = false,
        val isEmpty: Boolean = false,
        val offset: Long = 0,
        val length: Int = 0,
    )

    private data class DiffData(
        val patchFields: Map<String, ByteArray>,
        val packagesPatch: PackagesPatch,
        val patchPackages: LinkedHashMap<String, PatchEntry>,
    )

    private fun merge(baseFile: File, diffFile: File, outputFile: File): Pair<Boolean, Long> {
        val baseRepoBytes = runCatching { readBaseRepo(baseFile) }.getOrElse {
            throw IndexV2Parser.ParsingException(
                it.message.orEmpty(),
                IndexV2Parser.BaseParsingException()
            )
        }
        val baseRepo = baseRepoBytes?.let { parseElement(it) }
        val baseTimestamp = getRepoTimestamp(baseRepo)

        val blobFile = File.createTempFile("patch_packages_", ".blob")
        try {
            val diffData = runCatching { readDiff(diffFile, blobFile) }.getOrElse {
                throw IndexV2Parser.ParsingException(
                    it.message.orEmpty(),
                    IndexV2Parser.DiffParsingException()
                )
            }
            val repoPatch = diffData.patchFields["repo"]
            val diffRepo = repoPatch?.takeIf { it !== NULL_BYTES }?.let { parseElement(it) }
            val diffTimestamp = getRepoTimestamp(diffRepo)

            if (diffTimestamp <= baseTimestamp) {
                return false to baseTimestamp
            }
            if (repoPatch === NULL_BYTES) {
                return false to baseTimestamp
            }

            val mergedRepoElement = when {
                baseRepo is JsonObject && diffRepo != null -> mergePatch(baseRepo, diffRepo)
                diffRepo != null                           -> diffRepo
                else                                       -> baseRepo
            }
            val mergedRepo = (mergedRepoElement as? JsonObject)?.let { repo ->
                val map = repo.toMutableMap()
                map["timestamp"] = JsonPrimitive(diffTimestamp)
                JsonObject(map)
            } ?: return false to baseTimestamp

            RandomAccessFile(blobFile, "r").use { blob ->
                outputFile.outputStream().use { output ->
                    val generator = factory.createGenerator(output)
                    generator.writeStartObject()
                    val baseSeenFields = mutableSetOf<String>()
                    var wrotePackages = false

                    baseFile.inputStream().use { input ->
                        factory.createParser(input).use { parser ->
                            expectStartObject(parser)
                            while (parser.nextToken() == JsonToken.FIELD_NAME) {
                                val key = parser.currentName()
                                parser.nextToken()
                                baseSeenFields += key
                                when (key) {
                                    "repo" -> {
                                        parser.skipChildren()
                                        generator.writeFieldName("repo")
                                        generator.writeRawValue(mergedRepo.toString())
                                    }

                                    "packages" -> {
                                        wrotePackages = true
                                        when (val packagesPatch = diffData.packagesPatch) {
                                            PackagesPatch.Null -> {
                                                parser.skipChildren()
                                            }

                                            is PackagesPatch.Raw -> {
                                                parser.skipChildren()
                                                generator.writeFieldName("packages")
                                                generator.writeRawValue(
                                                    packagesPatch.bytes.decodeToString()
                                                )
                                            }

                                            else -> {
                                                if (parser.currentToken == JsonToken.START_OBJECT) {
                                                    generator.writeFieldName("packages")
                                                    generator.writeStartObject()
                                                    while (parser.nextToken() == JsonToken.FIELD_NAME) {
                                                        val packageName = parser.currentName()
                                                        parser.nextToken()
                                                        val patch = diffData.patchPackages.remove(packageName)
                                                        if (patch != null && patch.isNull) {
                                                            parser.skipChildren()
                                                            continue
                                                        }
                                                        generator.writeFieldName(packageName)
                                                        if (patch == null || patch.isEmpty) {
                                                            generator.copyCurrentStructure(parser)
                                                        } else {
                                                            val baseBytes = copyValue(parser)
                                                            val patchBytes = readBlob(blob, patch)
                                                            val merged = mergePatch(
                                                                parseElement(baseBytes),
                                                                parseElement(patchBytes)
                                                            )
                                                            generator.writeRawValue(merged.toString())
                                                        }
                                                    }
                                                    // Remaining entries only exist in the diff
                                                    diffData.patchPackages.forEach { (name, patch) ->
                                                        if (patch.isNull || patch.isEmpty) return@forEach
                                                        generator.writeFieldName(name)
                                                        generator.writeRawValue(
                                                            readBlob(blob, patch).decodeToString()
                                                        )
                                                    }
                                                    generator.writeEndObject()
                                                } else {
                                                    parser.skipChildren()
                                                    generator.writeFieldName("packages")
                                                    writePatchPackagesRaw(
                                                        generator,
                                                        diffData.patchPackages,
                                                        blob,
                                                        includeNull = true
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    else -> {
                                        val patch = diffData.patchFields[key]
                                        when {
                                            patch == null || isJsonEmptyObject(patch) -> {
                                                generator.writeFieldName(key)
                                                generator.copyCurrentStructure(parser)
                                            }

                                            patch === NULL_BYTES -> {
                                                parser.skipChildren()
                                            }

                                            else -> {
                                                val baseBytes = copyValue(parser)
                                                val merged = mergePatch(
                                                    parseElement(baseBytes),
                                                    parseElement(patch)
                                                )
                                                generator.writeFieldName(key)
                                                generator.writeRawValue(merged.toString())
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Top-level fields present only in the diff
                    diffData.patchFields.forEach { (key, patch) ->
                        if (key in baseSeenFields) return@forEach
                        when (key) {
                            "repo" -> {
                                if (patch !== NULL_BYTES) {
                                    generator.writeFieldName("repo")
                                    generator.writeRawValue(mergedRepo.toString())
                                }
                            }

                            else -> {
                                if (patch === NULL_BYTES || isJsonEmptyObject(patch)) return@forEach
                                generator.writeFieldName(key)
                                generator.writeRawValue(patch.decodeToString())
                            }
                        }
                    }

                    if (!wrotePackages && "packages" !in baseSeenFields) {
                        when (val packagesPatch = diffData.packagesPatch) {
                            PackagesPatch.Absent, PackagesPatch.Null -> Unit
                            is PackagesPatch.Raw -> {
                                generator.writeFieldName("packages")
                                generator.writeRawValue(packagesPatch.bytes.decodeToString())
                            }

                            PackagesPatch.Entries -> {
                                generator.writeFieldName("packages")
                                writePatchPackagesRaw(
                                    generator,
                                    diffData.patchPackages,
                                    blob,
                                    includeNull = true
                                )
                            }
                        }
                    }

                    generator.writeEndObject()
                    generator.flush()
                }
            }
            return true to diffTimestamp
        } finally {
            blobFile.delete()
        }
    }

    private fun writePatchPackagesRaw(
        generator: com.fasterxml.jackson.core.JsonGenerator,
        patchPackages: Map<String, PatchEntry>,
        blob: RandomAccessFile,
        includeNull: Boolean,
    ) {
        generator.writeStartObject()
        patchPackages.forEach { (name, patch) ->
            if (patch.isNull && !includeNull) return@forEach
            generator.writeFieldName(name)
            if (patch.isNull) {
                generator.writeNull()
            } else {
                generator.writeRawValue(readBlob(blob, patch).decodeToString())
            }
        }
        generator.writeEndObject()
    }

    private fun readBaseRepo(file: File): ByteArray? {
        var repoBytes: ByteArray? = null
        file.inputStream().use { input ->
            factory.createParser(input).use { parser ->
                expectStartObject(parser)
                while (parser.nextToken() == JsonToken.FIELD_NAME) {
                    val key = parser.currentName()
                    parser.nextToken()
                    if (key == "repo" && parser.currentToken != JsonToken.VALUE_NULL) {
                        repoBytes = copyValue(parser)
                    } else {
                        parser.skipChildren()
                    }
                }
            }
        }
        return repoBytes
    }

    private fun readDiff(file: File, blobFile: File): DiffData {
        val patchFields = LinkedHashMap<String, ByteArray>()
        val patchPackages = LinkedHashMap<String, PatchEntry>()
        var packagesPatch: PackagesPatch = PackagesPatch.Absent
        var blobOffset = 0L

        RandomAccessFile(blobFile, "rw").use { blob ->
            file.inputStream().use { input ->
                factory.createParser(input).use { parser ->
                    expectStartObject(parser)
                    while (parser.nextToken() == JsonToken.FIELD_NAME) {
                        val key = parser.currentName()
                        parser.nextToken()
                        when (key) {
                            "packages" -> when (parser.currentToken) {
                                JsonToken.VALUE_NULL -> packagesPatch = PackagesPatch.Null
                                JsonToken.START_OBJECT -> {
                                    var count = 0
                                    while (parser.nextToken() == JsonToken.FIELD_NAME) {
                                        val packageName = parser.currentName()
                                        parser.nextToken()
                                        count++
                                        if (parser.currentToken == JsonToken.VALUE_NULL) {
                                            patchPackages[packageName] = PatchEntry(isNull = true)
                                        } else {
                                            val bytes = copyValue(parser)
                                            val offset = blobOffset
                                            blob.seek(blobOffset)
                                            blob.write(bytes)
                                            blobOffset += bytes.size
                                            patchPackages[packageName] = PatchEntry(
                                                isEmpty = isJsonEmptyObject(bytes),
                                                offset = offset,
                                                length = bytes.size,
                                            )
                                        }
                                    }
                                    packagesPatch = if (count == 0) {
                                        PackagesPatch.Absent
                                    } else {
                                        PackagesPatch.Entries
                                    }
                                }

                                else -> packagesPatch = PackagesPatch.Raw(copyValue(parser))
                            }

                            else -> {
                                patchFields[key] = if (parser.currentToken == JsonToken.VALUE_NULL) {
                                    NULL_BYTES
                                } else {
                                    copyValue(parser)
                                }
                            }
                        }
                    }
                }
            }
        }
        return DiffData(patchFields, packagesPatch, patchPackages)
    }

    private fun readBlob(blob: RandomAccessFile, patch: PatchEntry): ByteArray {
        val bytes = ByteArray(patch.length)
        blob.seek(patch.offset)
        blob.readFully(bytes)
        return bytes
    }

    private fun expectStartObject(parser: JsonParser) {
        if (parser.nextToken() != JsonToken.START_OBJECT) {
            throw IllegalArgumentException("Index-V2 root must be an object")
        }
    }

    private fun copyValue(parser: JsonParser): ByteArray {
        val output = ByteArrayOutputStream()
        factory.createGenerator(output).use { generator ->
            generator.copyCurrentStructure(parser)
        }
        return output.toByteArray()
    }

    private fun isJsonEmptyObject(bytes: ByteArray): Boolean =
        bytes.decodeToString().trim() == "{}"

    private fun parseElement(bytes: ByteArray): JsonElement =
        json.parseToJsonElement(bytes.decodeToString())

    /**
     * Applies a JSON Merge Patch (RFC 7386) to the target JSON element. RFC 7386 rules:
     * - If patch is not an object, replace target entirely
     * - If patch value is null, remove the key from target
     * - If patch value is an object, recursively merge with target
     * - Otherwise, replace target value with patch value
     */
    private fun mergePatch(target: JsonElement, patch: JsonElement): JsonElement {
        if (patch !is JsonObject || target !is JsonObject) return patch
        val result = target.toMutableMap()

        for ((key, value) in patch) {
            // No change when object is empty
            if (value is JsonObject && value.isEmpty()) continue

            when (value) {
                // Remove null objects
                is JsonNull -> {
                    result.remove(key)
                }

                // Recursively merge objects
                is JsonObject -> {
                    val targetValue = target[key]
                    result[key] = if (targetValue is JsonObject) {
                        mergePatch(targetValue, value)
                    } else {
                        // If target doesn't have this key or it's not an object, use the patch value
                        value
                    }
                }

                // Replace primitive values entirely
                else -> {
                    result[key] = value
                }
            }
        }

        return JsonObject(result)
    }

    private fun getRepoTimestamp(repo: JsonElement?): Long =
        ((repo as? JsonObject)?.get("timestamp") as? JsonPrimitive)?.longOrNull ?: 0L

    override fun close() {
        // Cleanup when needed
    }

    companion object {
        private val NULL_BYTES = ByteArray(0)
    }
}
