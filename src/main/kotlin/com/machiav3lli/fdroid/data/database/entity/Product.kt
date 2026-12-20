package com.machiav3lli.fdroid.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.DatabaseView
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Relation
import com.machiav3lli.fdroid.ROW_ADDED
import com.machiav3lli.fdroid.ROW_AUTHOR
import com.machiav3lli.fdroid.ROW_AUTHOR_NAME
import com.machiav3lli.fdroid.ROW_CATEGORIES
import com.machiav3lli.fdroid.ROW_COMPATIBLE
import com.machiav3lli.fdroid.ROW_DISPLAY_VERSION
import com.machiav3lli.fdroid.ROW_ICON
import com.machiav3lli.fdroid.ROW_LABEL
import com.machiav3lli.fdroid.ROW_LICENSES
import com.machiav3lli.fdroid.ROW_METADATA_ICON
import com.machiav3lli.fdroid.ROW_PACKAGE_NAME
import com.machiav3lli.fdroid.ROW_REPOSITORY_ID
import com.machiav3lli.fdroid.ROW_SELECTED_SIGNATURES
import com.machiav3lli.fdroid.ROW_SUMMARY
import com.machiav3lli.fdroid.ROW_UPDATED
import com.machiav3lli.fdroid.ROW_VERSION_CODE
import com.machiav3lli.fdroid.TABLE_PRODUCT
import com.machiav3lli.fdroid.TABLE_PRODUCT_TEMP
import com.machiav3lli.fdroid.data.content.Preferences
import com.machiav3lli.fdroid.data.entity.Author
import com.machiav3lli.fdroid.data.entity.Donate
import com.machiav3lli.fdroid.data.entity.ProductItem
import com.machiav3lli.fdroid.utils.extension.android.Android
import com.machiav3lli.fdroid.utils.extension.text.nullIfEmpty
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Entity(
    tableName = TABLE_PRODUCT,
    primaryKeys = [ROW_REPOSITORY_ID, ROW_PACKAGE_NAME],
    indices = [
        Index(value = [ROW_PACKAGE_NAME]),
        Index(value = [ROW_REPOSITORY_ID, ROW_PACKAGE_NAME], unique = true),
        Index(value = [ROW_LABEL]),
        Index(value = [ROW_ADDED]),
        Index(value = [ROW_UPDATED]),
        Index(value = [ROW_AUTHOR]),
        Index(value = [ROW_PACKAGE_NAME, ROW_ICON, ROW_METADATA_ICON]),
        Index(value = [ROW_LICENSES]),
    ]
)
@Serializable
open class Product(
    val repositoryId: Long,
    val packageName: String,
) {
    // TODO make all vals
    var label: String = ""
    var summary: String = ""
    var description: String = ""
    var added: Long = 0L
    var updated: Long = 0L
    var icon: String = ""
    var metadataIcon: String = ""
    var categories: List<String> = emptyList()
    var antiFeatures: List<String> = emptyList()
    var licenses: List<String> = emptyList()
    var donates: List<Donate> = emptyList()
    var screenshots: List<String> = emptyList()
    var suggestedVersionCode: Long = 0L
    var author: Author = Author()
    var source: String = ""
    var web: String = ""
    var video: String = ""
    var tracker: String = ""

    @ColumnInfo(defaultValue = "")
    var translation: String = ""
    var changelog: String = ""
    var whatsNew: String = ""

    @ColumnInfo(defaultValue = "")
    var displayVersion: String = ""

    @ColumnInfo(defaultValue = "0")
    var versionCode: Long = 0L

    @ColumnInfo(defaultValue = "0")
    var compatible: Boolean = false

    @ColumnInfo(defaultValue = "")
    var selectedSignatures: String = ""

    @ColumnInfo(defaultValue = "")
    var authorName: String = ""

    constructor(
        repositoryId: Long,
        packageName: String,
        label: String,
        summary: String,
        description: String,
        added: Long,
        updated: Long,
        icon: String,
        metadataIcon: String,
        categories: List<String>,
        antiFeatures: List<String>,
        licenses: List<String>,
        donates: List<Donate>,
        screenshots: List<String>,
        suggestedVersionCode: Long = 0L,
        author: Author = Author(),
        source: String = "",
        web: String = "",
        video: String = "",
        tracker: String = "",
        translation: String = "",
        changelog: String = "",
        whatsNew: String = "",
        displayVersion: String = "",
        versionCode: Long = 0L,
        compatible: Boolean = false,
        selectedSignatures: String = "",
        authorName: String = "",
    ) : this(repositoryId, packageName) {
        this.label = label
        this.summary = summary
        this.description = description
        this.added = added
        this.updated = updated
        this.icon = icon
        this.metadataIcon = metadataIcon
        this.categories = categories
        this.antiFeatures = antiFeatures
        this.licenses = licenses
        this.donates = donates
        this.screenshots = screenshots
        this.suggestedVersionCode = suggestedVersionCode
        this.author = author
        this.source = source
        this.web = web
        this.video = video
        this.tracker = tracker
        this.translation = translation
        this.changelog = changelog
        this.whatsNew = whatsNew
        this.displayVersion = displayVersion
        this.versionCode = versionCode
        this.compatible = compatible
        this.selectedSignatures = selectedSignatures
        this.authorName = authorName
    }

    fun toJSON() = Json.encodeToString(this)

    companion object {
        fun fromJson(json: String) = Json.decodeFromString<Product>(json)
    }
}


@Entity(tableName = TABLE_PRODUCT_TEMP)
class ProductTemp(
    repositoryId: Long,
    packageName: String,
    label: String,
    summary: String,
    description: String,
    added: Long,
    updated: Long,
    icon: String,
    metadataIcon: String,
    categories: List<String>,
    antiFeatures: List<String>,
    licenses: List<String>,
    donates: List<Donate>,
    screenshots: List<String>,
    suggestedVersionCode: Long = 0L,
    author: Author = Author(),
    source: String = "",
    web: String = "",
    video: String = "",
    translation: String = "",
    tracker: String = "",
    changelog: String = "",
    whatsNew: String = "",
    displayVersion: String = "",
    versionCode: Long = 0L,
    compatible: Boolean = false,
    selectedSignatures: String = "",
    authorName: String = "",
) : Product(
    repositoryId = repositoryId,
    packageName = packageName,
    label = label,
    summary = summary,
    description = description,
    added = added,
    updated = updated,
    icon = icon,
    metadataIcon = metadataIcon,
    categories = categories,
    antiFeatures = antiFeatures,
    licenses = licenses,
    donates = donates,
    screenshots = screenshots,
    suggestedVersionCode = suggestedVersionCode,
    author = author,
    source = source,
    web = web,
    video = video,
    translation = translation,
    tracker = tracker,
    changelog = changelog,
    whatsNew = whatsNew,
    displayVersion = displayVersion,
    versionCode = versionCode,
    compatible = compatible,
    selectedSignatures = selectedSignatures,
    authorName = authorName,
)

fun Product.asProductTemp(): ProductTemp = ProductTemp(
    repositoryId = repositoryId,
    packageName = packageName,
    label = label,
    summary = summary,
    description = description,
    added = added,
    updated = updated,
    icon = icon,
    metadataIcon = metadataIcon,
    categories = categories,
    antiFeatures = antiFeatures,
    licenses = licenses,
    donates = donates,
    screenshots = screenshots,
    suggestedVersionCode = suggestedVersionCode,
    author = author,
    source = source,
    web = web,
    video = video,
    translation = translation,
    tracker = tracker,
    changelog = changelog,
    whatsNew = whatsNew,
    displayVersion = displayVersion,
    versionCode = versionCode,
    compatible = compatible,
    selectedSignatures = selectedSignatures,
    authorName = authorName,
)

data class ProductListItem(
    @ColumnInfo(name = ROW_REPOSITORY_ID) val repositoryId: Long,
    @ColumnInfo(name = ROW_PACKAGE_NAME) val packageName: String,
    @ColumnInfo(name = ROW_LABEL) val label: String,
    @ColumnInfo(name = ROW_SUMMARY) val summary: String,
    @ColumnInfo(name = ROW_ICON) val icon: String,
    @ColumnInfo(name = ROW_METADATA_ICON) val metadataIcon: String,
    @ColumnInfo(name = ROW_AUTHOR_NAME) val authorName: String,
    @ColumnInfo(name = ROW_CATEGORIES) val categories: List<String>,
    @ColumnInfo(name = ROW_ADDED) val added: Long,
    @ColumnInfo(name = ROW_DISPLAY_VERSION) val displayVersion: String,
    @ColumnInfo(name = ROW_VERSION_CODE) val versionCode: Long,
    @ColumnInfo(name = ROW_COMPATIBLE) val compatible: Boolean,
    @ColumnInfo(name = ROW_SELECTED_SIGNATURES) val selectedSignatures: String,
    @ColumnInfo(defaultValue = "0") val matchRank: Int = 0,
) {
    fun toItem(installed: Installed? = null): ProductItem {
        val signatures = selectedSignatures.split(',').filter { it.isNotEmpty() }
        return ProductItem(
            repositoryId = repositoryId,
            packageName = packageName,
            name = label,
            developer = authorName,
            summary = summary,
            icon = icon,
            metadataIcon = metadataIcon,
            version = displayVersion,
            installedVersion = installed?.version ?: "",
            compatible = compatible,
            canUpdate = installed != null && compatible && versionCode > installed.versionCode &&
                    (Preferences[Preferences.Key.DisableSignatureCheck] ||
                            signatures.any { it in installed.signatures }),
            launchable = !installed?.launcherActivities.isNullOrEmpty(),
            categories = categories.toPersistentSet(),
            matchRank = matchRank,
        )
    }
}

data class Licenses(
    val licenses: List<String>,
)

data class EmbeddedProduct(
    @Embedded val product: Product,
    @Relation(
        parentColumn = ROW_PACKAGE_NAME,
        entityColumn = ROW_PACKAGE_NAME,
    )
    val releases: List<Release> = emptyList(),
) {
    val selectedReleases: List<Release>
        get() = releases
            .filter { it.selected }
            .distinctBy(Release::identifier)
            .sortedByDescending { it.versionCode }

    val displayRelease: Release?
        get() = selectedReleases.firstOrNull() ?: releases.firstOrNull()

    val version: String
        get() = displayRelease?.version.orEmpty()

    val versionCode: Long
        get() = selectedReleases.firstOrNull { it.incompatibilities.isEmpty() }?.versionCode
            ?: 0L

    val productSignatures: List<String>
        get() = selectedReleases
            .filter { it.repositoryId == product.repositoryId }
            .mapNotNull { it.signature.nullIfEmpty() }
            .distinct()

    val compatible: Boolean
        get() = selectedReleases.any { it.incompatibilities.isEmpty() }

    fun canUpdate(installed: Installed?): Boolean = installed != null &&
            compatible &&
            (selectedReleases.filter { it.versionCode > installed.versionCode }
                .any { it.signature in installed.signatures } ||
                    (versionCode > installed.versionCode && Preferences[Preferences.Key.DisableSignatureCheck]))

    fun refreshReleases(
        features: Set<String>,
        unstable: Boolean,
    ): List<Release> {
        val releaseIncompsPairs = releases.distinctBy { it.identifier }
            .sortedByDescending { it.versionCode }
            .map { release ->
                val incompatibilities = mutableListOf<Release.Incompatibility>()
                if (release.minSdkVersion > 0 && Android.sdk < release.minSdkVersion) {
                    incompatibilities += Release.Incompatibility.MinSdk
                }
                if (release.maxSdkVersion > 0 && Android.sdk > release.maxSdkVersion) {
                    incompatibilities += Release.Incompatibility.MaxSdk
                }
                if (release.platforms.isNotEmpty() && release.platforms.intersect(Android.platforms)
                        .isEmpty()
                ) {
                    incompatibilities += Release.Incompatibility.Platform
                }
                incompatibilities += (release.features - features).sorted()
                    .map { Release.Incompatibility.Feature(it) }
                Pair(release, incompatibilities as List<Release.Incompatibility>)
            }.toImmutableList()

        val selectablePredicate: (Release) -> Boolean = {
            unstable || (!it.releaseChannels.contains("Beta") &&
                    (product.suggestedVersionCode <= 0 || it.versionCode <= product.suggestedVersionCode))
        }
        val firstSelected =
            releaseIncompsPairs.firstOrNull { it.second.isEmpty() && selectablePredicate(it.first) }
                ?: releaseIncompsPairs.firstOrNull { selectablePredicate(it.first) }

        // TODO update releases
        return releaseIncompsPairs.map { (release, incompatibilities) ->
            release
                .copy(
                    incompatibilities = incompatibilities,
                    selected = firstSelected
                        ?.let { it.first.versionCode == release.versionCode && it.second == incompatibilities } == true)
        }
    }

    fun toItem(installed: Installed? = null): ProductItem =
        ProductItem(
            repositoryId = product.repositoryId,
            packageName = product.packageName,
            name = product.label,
            developer = product.author.name,
            summary = product.summary,
            icon = product.icon,
            metadataIcon = product.metadataIcon,
            version = version,
            installedVersion = installed?.version ?: "",
            compatible = compatible,
            canUpdate = canUpdate(installed),
            launchable = !installed?.launcherActivities.isNullOrEmpty(),
            categories = product.categories.toPersistentSet(),
            matchRank = 0
        )
}

@DatabaseView(
    """
        SELECT mg.$ROW_PACKAGE_NAME   AS $ROW_PACKAGE_NAME,
               mg.$ROW_LABEL  AS $ROW_LABEL,
               mg.$ROW_REPOSITORY_ID  AS $ROW_REPOSITORY_ID,
               mg.$ROW_ICON           AS $ROW_ICON,
               mg.$ROW_METADATA_ICON  AS $ROW_METADATA_ICON
        FROM   $TABLE_PRODUCT AS mg
        JOIN (
            SELECT   $ROW_PACKAGE_NAME, MAX($ROW_UPDATED) AS latest
            FROM     $TABLE_PRODUCT
            GROUP BY $ROW_PACKAGE_NAME
        ) AS sg
        ON mg.$ROW_PACKAGE_NAME = sg.$ROW_PACKAGE_NAME AND mg.$ROW_UPDATED = sg.latest
    """
)
data class ProductIconDetails(
    val packageName: String,
    val label: String,
    val repositoryId: Long,
    val icon: String,
    val metadataIcon: String
)