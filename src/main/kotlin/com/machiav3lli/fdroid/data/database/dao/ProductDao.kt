package com.machiav3lli.fdroid.data.database.dao

import android.os.Build
import androidx.room.Dao
import androidx.room.MapColumn
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.machiav3lli.fdroid.FILTER_CATEGORY_ALL
import com.machiav3lli.fdroid.ROW_ADDED
import com.machiav3lli.fdroid.ROW_ANTIFEATURES
import com.machiav3lli.fdroid.ROW_AUTHOR
import com.machiav3lli.fdroid.ROW_AUTHOR_NAME
import com.machiav3lli.fdroid.ROW_CATEGORIES
import com.machiav3lli.fdroid.ROW_COMPATIBLE
import com.machiav3lli.fdroid.ROW_DISPLAY_VERSION
import com.machiav3lli.fdroid.ROW_ICON
import com.machiav3lli.fdroid.ROW_METADATA_ICON
import com.machiav3lli.fdroid.ROW_SELECTED_SIGNATURES
import com.machiav3lli.fdroid.ROW_SUMMARY
import com.machiav3lli.fdroid.ROW_ENABLED
import com.machiav3lli.fdroid.ROW_FAVORITE
import com.machiav3lli.fdroid.ROW_HAS_VULN
import com.machiav3lli.fdroid.ROW_ID
import com.machiav3lli.fdroid.ROW_IGNORED_VERSION
import com.machiav3lli.fdroid.ROW_IGNORE_UPDATES
import com.machiav3lli.fdroid.ROW_IGNORE_VULNS
import com.machiav3lli.fdroid.ROW_IS_COMPATIBLE
import com.machiav3lli.fdroid.ROW_LABEL
import com.machiav3lli.fdroid.ROW_LICENSES
import com.machiav3lli.fdroid.ROW_MINSDK_VERSION
import com.machiav3lli.fdroid.ROW_NAME
import com.machiav3lli.fdroid.ROW_PACKAGE_NAME
import com.machiav3lli.fdroid.ROW_REPOSITORY_ID
import com.machiav3lli.fdroid.ROW_SIGNATURE
import com.machiav3lli.fdroid.ROW_SIGNATURES
import com.machiav3lli.fdroid.ROW_TARGETSDK_VERSION
import com.machiav3lli.fdroid.ROW_UPDATED
import com.machiav3lli.fdroid.ROW_VERSION_CODE
import com.machiav3lli.fdroid.TABLE_CATEGORY
import com.machiav3lli.fdroid.TABLE_EXTRAS
import com.machiav3lli.fdroid.TABLE_INSTALLED
import com.machiav3lli.fdroid.TABLE_PRODUCT
import com.machiav3lli.fdroid.TABLE_PRODUCT_TEMP
import com.machiav3lli.fdroid.TABLE_RELEASE
import com.machiav3lli.fdroid.TABLE_REPOSITORY
import com.machiav3lli.fdroid.data.content.Preferences
import com.machiav3lli.fdroid.data.database.QueryBuilder
import com.machiav3lli.fdroid.data.database.entity.Category
import com.machiav3lli.fdroid.data.database.entity.EmbeddedProduct
import com.machiav3lli.fdroid.data.database.entity.Extras
import com.machiav3lli.fdroid.data.database.entity.Installed
import com.machiav3lli.fdroid.data.database.entity.Licenses
import com.machiav3lli.fdroid.data.database.entity.Product
import com.machiav3lli.fdroid.data.database.entity.ProductIconDetails
import com.machiav3lli.fdroid.data.database.entity.ProductListItem
import com.machiav3lli.fdroid.data.database.entity.ProductTemp
import com.machiav3lli.fdroid.data.database.entity.Repository
import com.machiav3lli.fdroid.data.entity.AntiFeature
import com.machiav3lli.fdroid.data.entity.Order
import com.machiav3lli.fdroid.data.entity.Request
import com.machiav3lli.fdroid.data.entity.Section
import com.machiav3lli.fdroid.data.entity.UpdateCategory
import com.machiav3lli.fdroid.utils.extension.android.Android
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

@Dao
interface ProductDao : BaseDao<Product> {
    @Query("SELECT COUNT(*) FROM $TABLE_PRODUCT WHERE repositoryId = :id")
    suspend fun countForRepository(id: Long): Long

    @Query("SELECT COUNT(*) FROM $TABLE_PRODUCT WHERE repositoryId = :id")
    fun countForRepositoryFlow(id: Long): Flow<Long>

    @Transaction
    @Query("SELECT * FROM $TABLE_PRODUCT WHERE repositoryId = :repoId ORDER BY label")
    fun productsForRepositoryFlow(repoId: Long): Flow<List<EmbeddedProduct>>

    @Query(
        """SELECT repositoryId, packageName, label, summary, icon, metadataIcon, authorName,
        categories, added, displayVersion, versionCode, compatible, selectedSignatures, 0 AS matchRank
        FROM $TABLE_PRODUCT WHERE repositoryId = :repoId ORDER BY label"""
    )
    fun productsListForRepositoryFlow(repoId: Long): Flow<List<ProductListItem>>

    @Query("SELECT EXISTS(SELECT 1 FROM $TABLE_PRODUCT WHERE packageName = :packageName)")
    suspend fun exists(packageName: String): Boolean

    @Transaction
    @Query("SELECT * FROM $TABLE_PRODUCT WHERE packageName = :packageName")
    suspend fun get(packageName: String): List<EmbeddedProduct>

    @Transaction
    @Query("SELECT * FROM $TABLE_PRODUCT WHERE packageName = :packageName")
    fun getFlow(packageName: String): Flow<List<EmbeddedProduct>>

    @Transaction
    @Query("SELECT * FROM $TABLE_PRODUCT WHERE packageName = :packageName AND repositoryId = :repoId")
    suspend fun get(packageName: String, repoId: Long): EmbeddedProduct?

    @Transaction
    @Query("SELECT * FROM $TABLE_PRODUCT WHERE packageName = :packageName AND repositoryId = :repoId")
    fun getFlow(packageName: String, repoId: Long): Flow<EmbeddedProduct?>

    @Query("SELECT * FROM producticondetails")
    fun getIconDetailsMapFlow(): Flow<Map<@MapColumn(columnName = ROW_PACKAGE_NAME) String, ProductIconDetails>>

    @Query("SELECT * FROM producticondetails ORDER BY $ROW_LABEL ASC")
    suspend fun getIconDetailsList(): List<ProductIconDetails>

    @Query("SELECT * FROM producticondetails ORDER BY $ROW_LABEL ASC")
    fun getIconDetailsListFlow(): Flow<List<ProductIconDetails>>

    @Query("DELETE FROM $TABLE_PRODUCT WHERE repositoryId = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT DISTINCT licenses FROM $TABLE_PRODUCT")
    suspend fun getAllLicenses(): List<Licenses>

    @Query("SELECT DISTINCT licenses FROM $TABLE_PRODUCT")
    fun getAllLicensesFlow(): Flow<List<Licenses>>

    @Transaction
    @Query("SELECT * FROM $TABLE_PRODUCT WHERE author LIKE '%' || :author || '%' ")
    fun getAuthorPackagesFlow(author: String): Flow<List<EmbeddedProduct>>

    @RawQuery
    suspend fun queryObject(query: SupportSQLiteQuery): List<EmbeddedProduct>

    @Transaction
    suspend fun queryObject(
        installed: Boolean, updates: Boolean,
        section: Section, filteredOutRepos: Set<String> = emptySet(),
        category: String = FILTER_CATEGORY_ALL, filteredAntiFeatures: Set<String> = emptySet(),
        filteredLicenses: Set<String> = emptySet(),
        order: Order, ascending: Boolean, numberOfItems: Int = 0,
        updateCategory: UpdateCategory = UpdateCategory.ALL,
        author: String = "", minMinSdkVersion: Int = 0, maxMinSdkVersion: Int = 0,
        minTargetSdkVersion: Int = 0, maxTargetSdkVersion: Int = 0,
    ): List<EmbeddedProduct> = queryObject(
        buildProductQuery(
            installed = installed,
            updates = updates,
            section = section,
            filteredOutRepos = filteredOutRepos,
            category = category,
            filteredAntiFeatures = filteredAntiFeatures,
            filteredLicenses = filteredLicenses,
            order = order,
            ascending = ascending,
            numberOfItems = numberOfItems,
            updateCategory = updateCategory,
            author = author,
            minMinSdkVersion = minMinSdkVersion,
            maxMinSdkVersion = maxMinSdkVersion,
            minTargetSdkVersion = minTargetSdkVersion,
            maxTargetSdkVersion = maxTargetSdkVersion,
        )
    )

    @Transaction
    @RawQuery(observedEntities = [Product::class, Installed::class, Extras::class, Repository::class, Category::class])
    fun queryFlowList(query: SupportSQLiteQuery): Flow<List<EmbeddedProduct>>

    @Transaction
    @RawQuery(observedEntities = [Product::class, Installed::class, Extras::class, Repository::class, Category::class])
    fun queryListFlowList(query: SupportSQLiteQuery): Flow<List<ProductListItem>>

    fun queryListFlow(request: Request): Flow<List<ProductListItem>> = queryListFlowList(
        buildProductQuery(
            installed = request.installed,
            updates = request.updates,
            section = request.section,
            filteredOutRepos = request.filteredOutRepos,
            category = request.category,
            filteredAntiFeatures = request.filteredAntiFeatures,
            filteredLicenses = request.filteredLicenses,
            blocklistedPackages = request.filteredPackages,
            order = request.order,
            ascending = request.ascending,
            numberOfItems = request.numberOfItems,
            updateCategory = request.updateCategory,
            minTargetSdkVersion = request.minTargetSDK,
            maxTargetSdkVersion = request.maxTargetSDK,
            minMinSdkVersion = request.minMinSDK,
            maxMinSdkVersion = request.maxMinSDK,
            listProjection = true,
            searchQuery = request.searchQuery,
        )
    )

    @Query(
        """SELECT repositoryId, packageName, label, summary, icon, metadataIcon, authorName,
        categories, added, displayVersion, versionCode, compatible, selectedSignatures, 0 AS matchRank
        FROM $TABLE_PRODUCT WHERE $ROW_AUTHOR_NAME LIKE '%' || :author || '%' """
    )
    fun getAuthorListFlow(author: String): Flow<List<ProductListItem>>

    fun queryFlowList(request: Request): Flow<List<EmbeddedProduct>> = queryFlowList(
        buildProductQuery(
            installed = request.installed,
            updates = request.updates,
            section = request.section,
            filteredOutRepos = request.filteredOutRepos,
            category = request.category,
            filteredAntiFeatures = request.filteredAntiFeatures,
            filteredLicenses = request.filteredLicenses,
            blocklistedPackages = request.filteredPackages,
            order = request.order,
            ascending = request.ascending,
            numberOfItems = request.numberOfItems,
            updateCategory = request.updateCategory,
            minTargetSdkVersion = request.minTargetSDK,
            maxTargetSdkVersion = request.maxTargetSDK,
            minMinSdkVersion = request.minMinSDK,
            maxMinSdkVersion = request.maxMinSDK,
        )
    )

    fun queryFlowOfPackages(pkgs: Set<String>): Flow<List<EmbeddedProduct>> = queryFlowList(
        buildProductQuery(
            installed = false,
            updates = false,
            section = Section.All,
            specificPackages = pkgs,
            order = Order.LAST_UPDATE,
            ascending = false,
            numberOfItems = pkgs.size,
        )
    )

    fun queryListFlowOfPackages(pkgs: Set<String>): Flow<List<ProductListItem>> = queryListFlowList(
        buildProductQuery(
            installed = false,
            updates = false,
            section = Section.All,
            specificPackages = pkgs,
            order = Order.LAST_UPDATE,
            ascending = false,
            numberOfItems = pkgs.size,
            listProjection = true,
        )
    )

    fun buildProductQuery(
        installed: Boolean,
        updates: Boolean,
        section: Section,
        filteredOutRepos: Set<String> = emptySet(),
        category: String = FILTER_CATEGORY_ALL,
        filteredAntiFeatures: Set<String> = emptySet(),
        filteredLicenses: Set<String> = emptySet(),
        specificPackages: Set<String> = emptySet(),
        blocklistedPackages: Set<String> = emptySet(),
        order: Order,
        ascending: Boolean = false,
        numberOfItems: Int = 0,
        updateCategory: UpdateCategory = UpdateCategory.ALL,
        author: String = "",
        minTargetSdkVersion: Int = 0,
        maxTargetSdkVersion: Int = 0,
        minMinSdkVersion: Int = 0,
        maxMinSdkVersion: Int = 0,
        listProjection: Boolean = false,
        searchQuery: String = "",
    ): SupportSQLiteQuery {
        val builder = QueryBuilder()

        if (section == Section.NONE) {
            return SimpleSQLiteQuery("SELECT * FROM $TABLE_PRODUCT LIMIT 0")
        }

        val searchPattern = searchQuery
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        val pattern = "%$searchPattern%"

        // Selection
        if (listProjection) {
            builder += """
            SELECT $TABLE_PRODUCT.$ROW_REPOSITORY_ID,
                   $TABLE_PRODUCT.$ROW_PACKAGE_NAME,
                   $TABLE_PRODUCT.$ROW_LABEL,
                   $TABLE_PRODUCT.$ROW_SUMMARY,
                   $TABLE_PRODUCT.$ROW_ICON,
                   $TABLE_PRODUCT.$ROW_METADATA_ICON,
                   $TABLE_PRODUCT.$ROW_AUTHOR_NAME,
                   $TABLE_PRODUCT.$ROW_CATEGORIES,
                   $TABLE_PRODUCT.$ROW_ADDED,
                   $TABLE_PRODUCT.$ROW_DISPLAY_VERSION,
                   $TABLE_PRODUCT.$ROW_VERSION_CODE,
                   $TABLE_PRODUCT.$ROW_COMPATIBLE,
                   $TABLE_PRODUCT.$ROW_SELECTED_SIGNATURES,
                   CASE WHEN ? = '' THEN 0 ELSE
                       (CASE WHEN $TABLE_PRODUCT.$ROW_LABEL || ' ' || $TABLE_PRODUCT.$ROW_PACKAGE_NAME
                           LIKE ? ESCAPE '\' THEN 7 ELSE 0 END
                       + CASE WHEN $TABLE_PRODUCT.$ROW_UPDATED >= ? THEN 3 ELSE 0 END
                       + CASE WHEN $TABLE_PRODUCT.$ROW_SUMMARY || ' ' || $TABLE_PRODUCT.$ROW_AUTHOR_NAME
                           LIKE ? ESCAPE '\' THEN 1 ELSE 0 END)
                   END AS matchRank
            """.trimIndent()
            builder.addArgument(searchQuery)
            builder.addArgument(pattern)
            builder.addArgument((System.currentTimeMillis() - TimeUnit.DAYS.toMillis(365)).toString())
            builder.addArgument(pattern)
        } else {
            builder += """
            SELECT $TABLE_PRODUCT.*,
            $TABLE_REPOSITORY.$ROW_ENABLED AS repo_enabled,
            $TABLE_EXTRAS.$ROW_FAVORITE AS is_favorite,
            $TABLE_INSTALLED.$ROW_VERSION_CODE AS installed_version_code,
            $TABLE_INSTALLED.$ROW_SIGNATURES AS installed_signature
            """
        }

        val hasValidUpdate = { columnAlias: String ->
            val RELEASE_ALIAS = "rel"
            """
            EXISTS (
                SELECT 1 FROM $TABLE_RELEASE $RELEASE_ALIAS 
                WHERE $RELEASE_ALIAS.$ROW_PACKAGE_NAME = $columnAlias.$ROW_PACKAGE_NAME 
                AND $RELEASE_ALIAS.$ROW_REPOSITORY_ID = $columnAlias.$ROW_REPOSITORY_ID
                AND $RELEASE_ALIAS.$ROW_VERSION_CODE > COALESCE(
                    (SELECT i.$ROW_VERSION_CODE FROM $TABLE_INSTALLED i WHERE i.$ROW_PACKAGE_NAME = $columnAlias.$ROW_PACKAGE_NAME),
                    0xffffffff
                )
                AND $RELEASE_ALIAS.$ROW_VERSION_CODE != COALESCE(
                    (SELECT e.$ROW_IGNORED_VERSION FROM $TABLE_EXTRAS e WHERE e.$ROW_PACKAGE_NAME = $columnAlias.$ROW_PACKAGE_NAME),
                    -1
                )
                AND $RELEASE_ALIAS.$ROW_IS_COMPATIBLE = 1
                ${
                if (Preferences[Preferences.Key.UpdateUnstable]) "" else """
                AND $RELEASE_ALIAS.releaseChannels NOT LIKE '%Beta%'
                """
            }
                ${
                if (Preferences[Preferences.Key.DisableSignatureCheck]) "" else """
                AND (
                    COALESCE((SELECT i.$ROW_SIGNATURES FROM $TABLE_INSTALLED i WHERE i.$ROW_PACKAGE_NAME = $columnAlias.$ROW_PACKAGE_NAME), '') = ''
                    OR (
                        (SELECT i.$ROW_SIGNATURES FROM $TABLE_INSTALLED i WHERE i.$ROW_PACKAGE_NAME = $columnAlias.$ROW_PACKAGE_NAME) LIKE ('%' || $RELEASE_ALIAS.$ROW_SIGNATURE || '%')
                        AND $RELEASE_ALIAS.$ROW_SIGNATURE != ''
                    )
                )
                """
            }
            )
            """.trimIndent()
        }

        // From & Joining
        builder += """
        FROM $TABLE_PRODUCT
        JOIN (
            SELECT p2.$ROW_PACKAGE_NAME,
                   p2.$ROW_REPOSITORY_ID,
                   ${
            if (Android.sdk(Build.VERSION_CODES.R)) {
                """
                   ROW_NUMBER() OVER (
                       PARTITION BY p2.$ROW_PACKAGE_NAME 
                       ORDER BY ${
                    if (updates) """
                       CASE WHEN ${hasValidUpdate("p2")} THEN 1 ELSE 0 END DESC,
                       """ else ""
                }
                       COALESCE(
                           (SELECT MAX(rel.$ROW_VERSION_CODE) 
                            FROM $TABLE_RELEASE rel 
                            WHERE rel.$ROW_PACKAGE_NAME = p2.$ROW_PACKAGE_NAME 
                            AND rel.$ROW_REPOSITORY_ID = p2.$ROW_REPOSITORY_ID), 
                           0
                       ) DESC
                   ) as rn"""
            } else {
                """
                   (SELECT COUNT(*)
                    FROM $TABLE_PRODUCT p3
                    JOIN $TABLE_REPOSITORY r3 ON p3.$ROW_REPOSITORY_ID = r3.$ROW_ID
                    WHERE p3.$ROW_PACKAGE_NAME = p2.$ROW_PACKAGE_NAME
                    AND r3.$ROW_ENABLED = 1
                    AND p3.$ROW_REPOSITORY_ID NOT LIKE '%[^0-9]%'
                    ${
                    if (filteredOutRepos.isNotEmpty()) "AND p3.$ROW_REPOSITORY_ID NOT IN (${
                        filteredOutRepos.joinToString(
                            ","
                        )
                    })" else ""
                }
                    AND (${
                    if (updates) """
                        ${hasValidUpdate("p3")} > ${hasValidUpdate("p2")}
                        OR (${hasValidUpdate("p3")} = ${hasValidUpdate("p2")} AND
                        """ else ""
                }
                    COALESCE(
                        (SELECT MAX(rel.$ROW_VERSION_CODE) 
                         FROM $TABLE_RELEASE rel 
                         WHERE rel.$ROW_PACKAGE_NAME = p3.$ROW_PACKAGE_NAME 
                         AND rel.$ROW_REPOSITORY_ID = p3.$ROW_REPOSITORY_ID), 
                        0
                    ) > COALESCE(
                        (SELECT MAX(rel.$ROW_VERSION_CODE) 
                         FROM $TABLE_RELEASE rel 
                         WHERE rel.$ROW_PACKAGE_NAME = p2.$ROW_PACKAGE_NAME 
                         AND rel.$ROW_REPOSITORY_ID = p2.$ROW_REPOSITORY_ID), 
                        0
                    )
                    ${if (updates) ")" else ""}
                    )
                   ) + 1 as rn
                   """
            }
        }
            FROM $TABLE_PRODUCT p2
            JOIN $TABLE_REPOSITORY r2 ON p2.$ROW_REPOSITORY_ID = r2.$ROW_ID
            WHERE r2.$ROW_ENABLED = 1
            AND p2.$ROW_REPOSITORY_ID NOT LIKE '%[^0-9]%'
            ${
            if (filteredOutRepos.isNotEmpty()) "AND p2.$ROW_REPOSITORY_ID NOT IN (${
                filteredOutRepos.joinToString(
                    ","
                )
            })" else ""
        }
        ) ranked_products ON $TABLE_PRODUCT.$ROW_PACKAGE_NAME = ranked_products.$ROW_PACKAGE_NAME
                          AND $TABLE_PRODUCT.$ROW_REPOSITORY_ID = ranked_products.$ROW_REPOSITORY_ID
                          AND ranked_products.rn = 1
        JOIN $TABLE_REPOSITORY ON $TABLE_PRODUCT.$ROW_REPOSITORY_ID = $TABLE_REPOSITORY.$ROW_ID
        ${if (!installed && !updates) "LEFT " else ""}JOIN $TABLE_INSTALLED ON $TABLE_PRODUCT.$ROW_PACKAGE_NAME = $TABLE_INSTALLED.$ROW_PACKAGE_NAME
        LEFT JOIN $TABLE_EXTRAS ON $TABLE_PRODUCT.$ROW_PACKAGE_NAME = $TABLE_EXTRAS.$ROW_PACKAGE_NAME
        LEFT JOIN $TABLE_CATEGORY ON $TABLE_PRODUCT.$ROW_PACKAGE_NAME = $TABLE_CATEGORY.$ROW_PACKAGE_NAME
        """

        // Filtering
        val whereConditions = mutableListOf<String>()

        if (specificPackages.isNotEmpty()) {
            whereConditions.add(
                "$TABLE_PRODUCT.$ROW_PACKAGE_NAME IN (${
                    specificPackages.joinToString(",", transform = { "'$it'" })
                })"
            )
        }

        if (blocklistedPackages.isNotEmpty()) {
            whereConditions.add(
                "$TABLE_PRODUCT.$ROW_PACKAGE_NAME NOT IN (${
                    blocklistedPackages.joinToString(",", transform = { "'$it'" })
                })"
            )
        }

        if (author.isNotEmpty()) {
            whereConditions.add("$TABLE_PRODUCT.$ROW_AUTHOR_NAME LIKE '%' || ? || '%'")
            builder.addArgument(author)
        }

        if (listProjection && searchQuery.isNotEmpty()) {
            whereConditions.add(
                """($TABLE_PRODUCT.$ROW_LABEL LIKE ? ESCAPE '\'
                    OR $TABLE_PRODUCT.$ROW_PACKAGE_NAME LIKE ? ESCAPE '\'
                    OR $TABLE_PRODUCT.$ROW_AUTHOR_NAME LIKE ? ESCAPE '\'
                    OR $TABLE_PRODUCT.$ROW_SUMMARY LIKE ? ESCAPE '\'
                    OR $TABLE_PRODUCT.description LIKE ? ESCAPE '\')""".trimIndent()
            )
            repeat(5) { builder.addArgument(pattern) }
        }

        //// Groups
        if (category != FILTER_CATEGORY_ALL) {
            whereConditions.add("$TABLE_CATEGORY.$ROW_NAME = ?")
            builder.addArgument(category)
        }

        filteredAntiFeatures.forEach {
            whereConditions.add("$TABLE_PRODUCT.$ROW_ANTIFEATURES NOT LIKE '%$it%'")
        }

        filteredLicenses.forEach {
            whereConditions.add("$TABLE_PRODUCT.$ROW_LICENSES NOT LIKE '%$it%'")
        }

        if (section == Section.FAVORITE) {
            whereConditions.add("COALESCE($TABLE_EXTRAS.$ROW_FAVORITE, 0) != 0")
        }

        //// Update state
        when (updateCategory) {
            UpdateCategory.NEW     -> {
                whereConditions.add("$TABLE_PRODUCT.$ROW_ADDED = $TABLE_PRODUCT.$ROW_UPDATED")
                whereConditions.add(
                    """
                (SELECT COUNT(DISTINCT $TABLE_RELEASE.$ROW_VERSION_CODE) 
                FROM $TABLE_RELEASE 
                WHERE $TABLE_RELEASE.$ROW_PACKAGE_NAME = $TABLE_PRODUCT.$ROW_PACKAGE_NAME) = 1
                """.trimIndent()
                )
            }

            UpdateCategory.UPDATED -> {
                whereConditions.add(
                    """
                $TABLE_PRODUCT.$ROW_ADDED < $TABLE_PRODUCT.$ROW_UPDATED
                OR (SELECT COUNT(DISTINCT $TABLE_RELEASE.$ROW_VERSION_CODE) 
                FROM $TABLE_RELEASE
                WHERE $TABLE_RELEASE.$ROW_PACKAGE_NAME = $TABLE_PRODUCT.$ROW_PACKAGE_NAME) != 1
                """.trimIndent()
                )
            }

            else                   -> {}
        }

        if (updates) {
            whereConditions.add(
                """
            COALESCE($TABLE_EXTRAS.$ROW_IGNORE_UPDATES, 0) = 0
            AND EXISTS (
                SELECT 1 FROM $TABLE_RELEASE 
                WHERE $TABLE_RELEASE.$ROW_PACKAGE_NAME = $TABLE_PRODUCT.$ROW_PACKAGE_NAME
                AND $TABLE_RELEASE.$ROW_REPOSITORY_ID = $TABLE_PRODUCT.$ROW_REPOSITORY_ID
                AND $TABLE_RELEASE.$ROW_VERSION_CODE > COALESCE($TABLE_INSTALLED.$ROW_VERSION_CODE, 0xffffffff)
                AND $TABLE_RELEASE.$ROW_VERSION_CODE != COALESCE($TABLE_EXTRAS.$ROW_IGNORED_VERSION, -1)
                AND $TABLE_RELEASE.$ROW_IS_COMPATIBLE = 1
                ${
                    if (Preferences[Preferences.Key.UpdateUnstable]) "" else """
                AND $TABLE_RELEASE.releaseChannels NOT LIKE '%Beta%'
                """
                }
                ${
                    if (Preferences[Preferences.Key.DisableSignatureCheck]) "" else """
                AND ($TABLE_INSTALLED.$ROW_SIGNATURES = ''
                    OR ($TABLE_INSTALLED.$ROW_SIGNATURES LIKE ('%' || $TABLE_RELEASE.$ROW_SIGNATURE || '%')
                        AND $TABLE_RELEASE.$ROW_SIGNATURE != ''))
                """
                })
            """.trimIndent()
            )
        }

        //// SDK
        if (minTargetSdkVersion + maxTargetSdkVersion > 0) {
            whereConditions.add(
                """
            EXISTS (
                    SELECT 1 FROM $TABLE_RELEASE
                WHERE $TABLE_RELEASE.$ROW_PACKAGE_NAME = $TABLE_PRODUCT.$ROW_PACKAGE_NAME
                AND $TABLE_RELEASE.$ROW_REPOSITORY_ID = $TABLE_PRODUCT.$ROW_REPOSITORY_ID
                ${if (minTargetSdkVersion > 0) "AND $TABLE_RELEASE.$ROW_TARGETSDK_VERSION >= ?" else ""}
                ${if (maxTargetSdkVersion > 0) "AND $TABLE_RELEASE.$ROW_TARGETSDK_VERSION <= ?" else ""}
            )
        """.trimIndent()
            )
            if (minTargetSdkVersion > 0) builder.addArgument(minTargetSdkVersion.toString())
            if (maxTargetSdkVersion > 0) builder.addArgument(maxTargetSdkVersion.toString())
        }

        if (minMinSdkVersion + maxMinSdkVersion > 0) {
            whereConditions.add(
                """
            EXISTS (
                SELECT 1 FROM $TABLE_RELEASE
                WHERE $TABLE_RELEASE.$ROW_PACKAGE_NAME = $TABLE_PRODUCT.$ROW_PACKAGE_NAME
                AND $TABLE_RELEASE.$ROW_REPOSITORY_ID = $TABLE_PRODUCT.$ROW_REPOSITORY_ID
                ${if (minMinSdkVersion > 0) "AND $TABLE_RELEASE.$ROW_MINSDK_VERSION >= ?" else ""}
                ${if (maxMinSdkVersion > 0) "AND $TABLE_RELEASE.$ROW_MINSDK_VERSION <= ?" else ""}
            )
        """.trimIndent()
            )
            if (minMinSdkVersion > 0) builder.addArgument(minMinSdkVersion.toString())
            if (maxMinSdkVersion > 0) builder.addArgument(maxMinSdkVersion.toString())
        }

        if (whereConditions.isNotEmpty()) {
            builder += "WHERE (${whereConditions.joinToString(") AND (")})"
        }

        // Group By
        builder += "GROUP BY $TABLE_PRODUCT.$ROW_PACKAGE_NAME"

        // Ordering
        val orderByClause = when (order) {
            Order.NAME        -> "$TABLE_PRODUCT.$ROW_LABEL COLLATE LOCALIZED ${if (ascending) "ASC" else "DESC"}"
            Order.DATE_ADDED  -> "$TABLE_PRODUCT.$ROW_ADDED ${if (ascending) "ASC" else "DESC"}"
            Order.LAST_UPDATE -> "$TABLE_PRODUCT.$ROW_UPDATED ${if (ascending) "ASC" else "DESC"}"
        }
        if (listProjection && searchQuery.isNotEmpty()) {
            builder += "ORDER BY matchRank DESC, $orderByClause, $TABLE_PRODUCT.$ROW_LABEL COLLATE LOCALIZED ASC"
        } else {
            builder += "ORDER BY $orderByClause, $TABLE_PRODUCT.$ROW_LABEL COLLATE LOCALIZED ASC"
        }

        // Limit
        if (numberOfItems > 0) builder += "LIMIT $numberOfItems"

        return SimpleSQLiteQuery(builder.build(), builder.arguments.toTypedArray())
    }

    @Transaction
    suspend fun getInstalledProductsWithVulnerabilities(repoId: Long): List<EmbeddedProduct> =
        queryObject(
            SimpleSQLiteQuery(
                """
            SELECT $TABLE_PRODUCT.*
                FROM $TABLE_PRODUCT
                JOIN $TABLE_INSTALLED ON $TABLE_PRODUCT.$ROW_PACKAGE_NAME = $TABLE_INSTALLED.$ROW_PACKAGE_NAME
                LEFT JOIN $TABLE_EXTRAS ON $TABLE_PRODUCT.$ROW_PACKAGE_NAME = $TABLE_EXTRAS.$ROW_PACKAGE_NAME
                WHERE $TABLE_PRODUCT.$ROW_REPOSITORY_ID = ?
                    AND $TABLE_PRODUCT.$ROW_ANTIFEATURES LIKE '%${AntiFeature.KNOWN_VULN.key}%'
                AND COALESCE($TABLE_EXTRAS.$ROW_IGNORE_VULNS, 0) = 0
                AND EXISTS (
                        SELECT
                        1 FROM $TABLE_RELEASE 
                    WHERE $TABLE_RELEASE.$ROW_PACKAGE_NAME = $TABLE_PRODUCT.$ROW_PACKAGE_NAME
                        AND $TABLE_RELEASE.$ROW_REPOSITORY_ID = ?
                        AND $TABLE_RELEASE.$ROW_VERSION_CODE >= COALESCE($TABLE_INSTALLED.$ROW_VERSION_CODE, 0xffffffff)
                        AND $TABLE_RELEASE.$ROW_IS_COMPATIBLE = 1
                        AND $TABLE_RELEASE.$ROW_HAS_VULN = 1
                )
                GROUP BY $TABLE_PRODUCT.$ROW_PACKAGE_NAME
                ORDER BY $TABLE_PRODUCT.$ROW_LABEL COLLATE LOCALIZED ASC
            """.trimIndent(),
                arrayOf(repoId, repoId)
                //arrayOf(repoId)
            )
        )

    @Query("DELETE FROM $TABLE_PRODUCT")
    suspend fun emptyTable()
}

@Dao
interface ProductTempDao : BaseDao<ProductTemp> {
    @Query("SELECT * FROM $TABLE_PRODUCT_TEMP")
    suspend fun getAll(): Array<ProductTemp>

    @Query("SELECT * FROM $TABLE_PRODUCT_TEMP LIMIT :limit OFFSET :offset")
    suspend fun getBatch(limit: Int, offset: Int): List<ProductTemp>

    @Query("DELETE FROM $TABLE_PRODUCT_TEMP")
    suspend fun emptyTable()
}