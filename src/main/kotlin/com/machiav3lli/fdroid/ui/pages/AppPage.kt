package com.machiav3lli.fdroid.ui.pages

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.machiav3lli.fdroid.NeoActivity
import com.machiav3lli.fdroid.R
import com.machiav3lli.fdroid.data.content.Preferences
import com.machiav3lli.fdroid.data.database.entity.Release
import com.machiav3lli.fdroid.data.database.entity.Repository
import com.machiav3lli.fdroid.data.entity.ActionState
import com.machiav3lli.fdroid.data.entity.AntiFeature
import com.machiav3lli.fdroid.data.entity.DialogKey
import com.machiav3lli.fdroid.data.entity.DonateType
import com.machiav3lli.fdroid.manager.network.createIconUri
import com.machiav3lli.fdroid.manager.work.DownloadWorker
import com.machiav3lli.fdroid.ui.components.ClientsChart
import com.machiav3lli.fdroid.ui.components.ExpandableItemsBlock
import com.machiav3lli.fdroid.ui.components.RoundButton
import com.machiav3lli.fdroid.ui.components.ScreenshotItem
import com.machiav3lli.fdroid.ui.components.ScreenshotList
import com.machiav3lli.fdroid.ui.components.SegmentedTabButton
import com.machiav3lli.fdroid.ui.components.SimpleLineChart
import com.machiav3lli.fdroid.ui.components.SwitchRow
import com.machiav3lli.fdroid.ui.components.appsheet.AppInfoChips
import com.machiav3lli.fdroid.ui.components.appsheet.AppInfoHeader
import com.machiav3lli.fdroid.ui.components.appsheet.HtmlTextBlock
import com.machiav3lli.fdroid.ui.components.appsheet.LinkItem
import com.machiav3lli.fdroid.ui.components.appsheet.PrivacyPanel
import com.machiav3lli.fdroid.ui.components.appsheet.ReleaseItem
import com.machiav3lli.fdroid.ui.components.appsheet.SourceCodeButton
import com.machiav3lli.fdroid.ui.components.appsheet.TopBarHeader
import com.machiav3lli.fdroid.ui.components.appsheet.WarningCard
import com.machiav3lli.fdroid.ui.components.appsheet.appInfoChips
import com.machiav3lli.fdroid.ui.components.appsheet.downloadInfoChips
import com.machiav3lli.fdroid.ui.components.common.BottomSheet
import com.machiav3lli.fdroid.ui.components.privacy.PrivacyIndicatorsBar
import com.machiav3lli.fdroid.ui.compose.ProductsHorizontalRecycler
import com.machiav3lli.fdroid.ui.compose.icons.Phosphor
import com.machiav3lli.fdroid.ui.compose.icons.phosphor.CirclesFour
import com.machiav3lli.fdroid.ui.compose.icons.phosphor.Download
import com.machiav3lli.fdroid.ui.compose.icons.phosphor.X
import com.machiav3lli.fdroid.ui.compose.utils.blockBorderBottom
import com.machiav3lli.fdroid.ui.dialog.ActionSelectionDialogUI
import com.machiav3lli.fdroid.ui.dialog.BaseDialog
import com.machiav3lli.fdroid.ui.dialog.KeyDialogUI
import com.machiav3lli.fdroid.utils.extension.koinNeoViewModel
import com.machiav3lli.fdroid.utils.extension.text.nullIfEmpty
import com.machiav3lli.fdroid.utils.generateLinks
import com.machiav3lli.fdroid.utils.shareReleaseIntent
import com.machiav3lli.fdroid.utils.startLauncherActivity
import com.machiav3lli.fdroid.viewmodels.AppPageVM
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalCoroutinesApi::class
)
@Composable
fun AppPage(
    packageName: String,
    viewModel: AppPageVM = koinNeoViewModel(),
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val neoActivity = LocalActivity.current as NeoActivity
    val scope = rememberCoroutineScope()
    val showScreenshots = rememberSaveable { mutableStateOf(false) }
    val statsTab = rememberSaveable { mutableIntStateOf(0) }
    val openDialog = remember { mutableStateOf(false) }
    val dialogKey: MutableState<DialogKey?> = remember { mutableStateOf(null) }
    val pendingAction = remember { mutableStateOf<ActionState?>(null) }
    val pagerState = rememberPagerState(pageCount = { 2 })
    val currentPage by remember { derivedStateOf { pagerState.currentPage } }
    var screenshotPage by rememberSaveable { mutableIntStateOf(0) }
    val screenshotsPageState = rememberModalBottomSheetState(true)
    val appState by viewModel.coreAppState.collectAsStateWithLifecycle()
    val extraState by viewModel.extraAppState.collectAsStateWithLifecycle()
    val privacyState by viewModel.privacyPanelState.collectAsStateWithLifecycle()
    val downloadStatsState by viewModel.downloadStatsState.collectAsStateWithLifecycle()

    LaunchedEffect(packageName) {
        viewModel.setApp(packageName)
    }

    BackHandler(currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(0) }
    }

    val enableScreenshots by remember(Preferences[Preferences.Key.ShowScreenshots]) {
        derivedStateOf {
            Preferences[Preferences.Key.ShowScreenshots]
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val nestedScrollConnection = rememberNestedScrollInteropConnection()
    val coroutineScope = rememberCoroutineScope()

    val onUriClick = { uri: Uri, shouldConfirm: Boolean ->
        if (shouldConfirm && (uri.scheme == "http" || uri.scheme == "https")) {
            dialogKey.value = DialogKey.Link(uri)
            openDialog.value = true
            true
        } else {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                true
            } catch (e: ActivityNotFoundException) {
                e.printStackTrace()
                false
            }
        }
    }

    val snackBarMessage = stringResource(R.string.link_copied_to_clipboard)
    val snackBarAction = stringResource(R.string.open)
    val copyLinkToClipboard = { link: String ->
        val clipboardManager =
            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager.setPrimaryClip(ClipData.newPlainText(null, link))
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                message = snackBarMessage,
                actionLabel = snackBarAction,
                duration = SnackbarDuration.Short,
            ).apply {
                if (this == SnackbarResult.ActionPerformed) {
                    onUriClick(link.toUri(), false)
                }
            }
        }
    }

    val onReleaseClick = { release: Release ->
        // Release-list dialogs never carry a pending top-action;
        // drop any leftover state from a previously dismissed dialog.
        pendingAction.value = null
        val installedItem = appState.installed
        val incompatibilityCheck = when {
            release.incompatibilities.isNotEmpty()                               -> {
                DialogKey.ReleaseIncompatible(
                    release.incompatibilities,
                    release.platforms,
                    release.minSdkVersion,
                    release.maxSdkVersion
                )
            }

            installedItem != null
                    && installedItem.versionCode > release.versionCode
                    && !Preferences[Preferences.Key.DisableDownloadVersionCheck] -> {
                DialogKey.ReleaseIssue(R.string.incompatible_older_DESC)
            }

            installedItem != null
                    && release.signature !in installedItem.signatures
                    && !Preferences[Preferences.Key.DisableSignatureCheck]       -> {
                DialogKey.ReleaseIssue(R.string.incompatible_signature_DESC)
            }

            else                                                                 -> null
        }

        if (incompatibilityCheck != null) {
            dialogKey.value = incompatibilityCheck
            openDialog.value = true
        } else {
            val productRepository = appState.productRepos
                .firstOrNull { it.second.id == release.repositoryId }

            productRepository?.let { (product, repo) ->
                val action = {
                    DownloadWorker.enqueue(
                        packageName,
                        product.product.label,
                        repo,
                        release
                    )
                }

                if (Preferences[Preferences.Key.DownloadShowDialog]) {
                    dialogKey.value = DialogKey.Download(product.product.label, action)
                    openDialog.value = true
                } else {
                    action()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.actionErrors.collect { error ->
            snackbarHostState.showSnackbar(
                message = error,
                duration = SnackbarDuration.Short
            )
        }
    }

    val onActionClick: (ActionState) -> Unit = { action ->
        val confirmation = viewModel.getActionConfirmation(action)
        if (confirmation != null) {
            pendingAction.value = action
            dialogKey.value = confirmation
            openDialog.value = true
        } else {
            viewModel.executeAction(action, context)
        }
    }

    appState.suggestedProductRepo?.let { (eProduct, repo) ->
        val product = eProduct.product
        val displayRelease = eProduct.displayRelease
        val imageDataPair by remember(product, repo) {
            mutableStateOf(
                createIconUri(
                    product.icon,
                    repo.address,
                    repo.authentication
                )
            )
        }

        val screenshots by remember(product) {
            derivedStateOf {
                product.screenshots.map {
                    ScreenshotItem(it, repo)
                }
            }
        }

        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                        .padding(bottom = 8.dp),
                ) {
                    TopBarHeader(
                        appName = product.label,
                        packageName = product.packageName,
                        iconPair = imageDataPair,
                        state = extraState.downloadingState,
                        actions = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SourceCodeButton(
                                    sourceType = privacyState.privacyNote.sourceType,
                                    onClick = {
                                        onUriClick(
                                            (product.source.nullIfEmpty() ?: product.web).toUri(),
                                            true
                                        )
                                    },
                                    onLongClick = {
                                        product.source.let { link ->
                                            if (link.isNotEmpty()) copyLinkToClipboard(link)
                                        }
                                    }
                                )
                                RoundButton(
                                    icon = Phosphor.X,
                                    description = stringResource(id = R.string.cancel),
                                ) {
                                    onDismiss()
                                }
                            }
                        },
                    )
                    AppInfoChips(
                        eProduct.appInfoChips(
                            appState.canUpdate,
                            appState.isInstalled,
                            appState.isEnabled,
                            appState.installedVersion,
                            displayRelease,
                            appState.categoryDetails,
                        )
                    )
                    PrivacyIndicatorsBar(
                        modifier = Modifier.fillMaxWidth(),
                        physicalRank = privacyState.privacyNote.permissionsRankPhysical,
                        identificationRank = privacyState.privacyNote.permissionsRankIdentification,
                        sourceRank = privacyState.privacyNote.sourceRank,
                        antiFeaturesRank = privacyState.privacyNote.antiFeaturesRank,
                        physicalCount = privacyState.privacyData.physicalDataPermissions.values.flatten().size,
                        identificationCount = privacyState.privacyData.identificationDataPermissions.values.flatten().size,
                        antiFeaturesCount = privacyState.privacyData.antiFeatures.size,
                        currentPage = currentPage,
                        onNavigateClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    if (currentPage == 0) 1
                                    else 0
                                )
                            }
                        },
                    )
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { paddingValues ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .padding(paddingValues)
                    .blockBorderBottom(),
                beyondViewportPageCount = 1,
            ) { pageIndex ->
                if (pageIndex == 0) {
                    LazyColumn(
                        modifier = Modifier
                            .nestedScroll(nestedScrollConnection)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                    ) {
                        if (product.antiFeatures.contains(AntiFeature.KNOWN_VULN.key)) {
                            item {
                                WarningCard(stringResource(id = R.string.has_security_vulnerabilities))
                            }
                        }
                        item {
                            AppInfoHeader(
                                mainAction = extraState.mainAction,
                                possibleActions = extraState.subActions,
                                favState = { extraState.extras?.favorite == true },
                                onAction = onActionClick
                            )
                        }
                        item {
                            AnimatedVisibility(visible = appState.canUpdate) {
                                SwitchRow(
                                    text = stringResource(id = R.string.ignore_this_update),
                                    initSelected = { extraState.extras?.ignoredVersion == eProduct.versionCode },
                                    onCheckedChanged = {
                                        viewModel.setIgnoredVersion(
                                            product.packageName,
                                            if (it) eProduct.versionCode else 0
                                        )
                                    }
                                )
                            }
                            AnimatedVisibility(visible = privacyState.isInstalled) {
                                SwitchRow(
                                    text = stringResource(id = R.string.ignore_all_updates),
                                    initSelected = { extraState.extras?.ignoreUpdates == true },
                                    onCheckedChanged = {
                                        viewModel.setIgnoreUpdates(product.packageName, it)
                                    }
                                )
                            }
                            AnimatedVisibility(visible = privacyState.isInstalled) {
                                SwitchRow(
                                    text = stringResource(id = R.string.ignore_vulns),
                                    initSelected = { extraState.extras?.ignoreVulns == true },
                                    onCheckedChanged = {
                                        viewModel.setIgnoreVulns(product.packageName, it)
                                    }
                                )
                            }
                            AnimatedVisibility(visible = privacyState.isInstalled) {
                                SwitchRow(
                                    text = stringResource(id = R.string.allow_unstable_updates),
                                    initSelected = { extraState.extras?.allowUnstable == true },
                                    onCheckedChanged = {
                                        viewModel.setAllowUnstableUpdates(product.packageName, it)
                                    }
                                )
                            }
                        }
                        if (enableScreenshots) { // TODO add optional screenshots button
                            item {
                                ScreenshotList(
                                    screenShots = screenshots,
                                    video = product.video,
                                    onUriClick = { onUriClick(it, true) },
                                ) { index ->
                                    screenshotPage = index
                                    showScreenshots.value = true
                                }
                            }
                        }
                        item { // TODO add markdown parsing or not?
                            if ((product.description + product.summary).isNotEmpty()) HtmlTextBlock(
                                shortText = product.summary,
                                longText = product.description
                            ) {
                                onUriClick(it.toUri(), true)
                            }
                        }
                        val links = product.generateLinks(context)
                        item {
                            if (links.isNotEmpty()) {
                                ExpandableItemsBlock(heading = stringResource(id = R.string.links)) {
                                    links.forEach { item ->
                                        LinkItem(
                                            linkType = item,
                                            onClick = { link ->
                                                link?.let { onUriClick(it, true) }
                                            },
                                            onLongClick = { link ->
                                                copyLinkToClipboard(link.toString())
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (product.donates.isNotEmpty()) item {
                            ExpandableItemsBlock(heading = stringResource(id = R.string.donate)) {
                                product.donates.forEach { item ->
                                    LinkItem(
                                        linkType = DonateType(item, context),
                                        onClick = { link ->
                                            link?.let { onUriClick(it, true) }
                                        },
                                        onLongClick = { link ->
                                            copyLinkToClipboard(link.toString())
                                        }
                                    )
                                }
                            }
                        }
                        item {
                            if (extraState.authorProducts.isNotEmpty()) {
                                ExpandableItemsBlock(
                                    heading = stringResource(
                                        id = R.string.other_apps_by,
                                        product.author.name
                                    ),
                                ) {
                                    ProductsHorizontalRecycler(
                                        productsList = extraState.authorProducts,
                                        repositories = extraState.repositories.associateBy(
                                            Repository::id
                                        ),
                                        rowsNumber = 1,
                                    ) { item ->
                                        neoActivity.navigateProduct(item.packageName)
                                    }
                                }
                            }
                        }
                        if (downloadStatsState.monthlyMap.isNotEmpty()) {
                            item {
                                ExpandableItemsBlock(
                                    heading = stringResource(id = R.string.download_stats_iod),
                                    preExpanded = false,
                                ) {
                                    AppInfoChips(downloadStatsState.info.downloadInfoChips())
                                    SingleChoiceSegmentedButtonRow(
                                        modifier = Modifier
                                            .background(
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                shape = MaterialTheme.shapes.extraLarge,
                                            )
                                            .padding(horizontal = 4.dp),
                                    ) {
                                        SegmentedTabButton(
                                            text = stringResource(id = R.string.total),
                                            icon = Phosphor.Download,
                                            selected = {
                                                statsTab.intValue == 0
                                            },
                                            onClick = {
                                                statsTab.intValue = 0
                                            },
                                        )
                                        SegmentedTabButton(
                                            text = stringResource(id = R.string.clients),
                                            icon = Phosphor.CirclesFour,
                                            selected = {
                                                statsTab.intValue == 1
                                            },
                                            onClick = {
                                                statsTab.intValue = 1
                                            },
                                        )
                                    }
                                    when (statsTab.intValue) {
                                        0 -> SimpleLineChart(downloadStatsState.monthlyMap)
                                        1 -> ClientsChart(downloadStatsState.monthlyMap)
                                    }
                                }
                            }
                        }
                        item {
                            if (product.whatsNew.isNotEmpty()) {
                                ExpandableItemsBlock(
                                    heading = stringResource(id = R.string.changes),
                                    preExpanded = true,
                                ) {
                                    Text(
                                        product.whatsNew.trim { it <= ' ' },
                                        modifier = Modifier
                                            .padding(12.dp)
                                            .fillMaxWidth()
                                    )
                                }
                            }

                        }
                        item {
                            Text(
                                text = stringResource(
                                    id = if (appState.releaseItems.isEmpty()) R.string.no_releases
                                    else R.string.releases
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(start = 14.dp)
                            )
                        }
                        items(
                            items = appState.releaseItems,
                            key = { it.first.identifier },
                        ) { item ->
                            ReleaseItem(
                                release = item.first,
                                repository = item.second,
                                releaseState = item.third,
                                rbLog = item.fourth,
                                onDownloadClick = { release ->
                                    onReleaseClick(release)
                                },
                                onShareClick = {
                                    context.shareReleaseIntent(
                                        "${product.label} ${item.first.version}",
                                        it.getDownloadUrl(item.second)
                                    )
                                }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                } else {
                    PrivacyPanel(
                        modifier = Modifier
                            .nestedScroll(nestedScrollConnection)
                            .fillMaxSize(),
                        packageName,
                        viewModel,
                        copyLinkToClipboard,
                        onUriClick,
                    )
                }
            }

            if (showScreenshots.value) {
                BottomSheet(
                    sheetState = screenshotsPageState,
                    shape = RectangleShape,
                    onDismiss = {
                        scope.launch { screenshotsPageState.hide() }
                        showScreenshots.value = false
                    },
                ) {
                    ScreenshotsPage(
                        screenshots = screenshots,
                        page = screenshotPage
                    )
                }
            }

            if (openDialog.value) {
                BaseDialog(openDialogCustom = openDialog) {
                    when (dialogKey.value) {
                        is DialogKey.Launch -> ActionSelectionDialogUI(
                            titleId = R.string.launch,
                            options = (dialogKey.value as DialogKey.Launch)
                                .launcherActivities.toMap(),
                            onAction = { key ->
                                context.startLauncherActivity(
                                    (dialogKey.value as DialogKey.Launch).packageName,
                                    key
                                )
                                openDialog.value = false
                                dialogKey.value = null
                            },
                            onDismiss = {
                                openDialog.value = false
                                dialogKey.value = null
                            }
                        )

                        is DialogKey        -> KeyDialogUI(
                            key = dialogKey.value,
                            openDialog = openDialog,
                            primaryAction = {
                                when (val key = dialogKey.value) {
                                    is DialogKey.Link   -> {
                                        try {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, key.uri)
                                            )
                                        } catch (e: ActivityNotFoundException) {
                                            e.printStackTrace()
                                        }
                                    }

                                    is DialogKey.Action -> {
                                        val action = pendingAction.value

                                        // Dialogs from the release list (e.g. Download) carry
                                        // their work in key.action(), dialogs from the top
                                        // action flow carry it in pendingAction.
                                        if (Preferences[Preferences.Key.ActionLockDialog] != Preferences.ActionLock.None) {
                                            neoActivity.launchLockPrompt {
                                                key.action()
                                                if (action != null) {
                                                    viewModel.executeAction(action, context)
                                                }
                                                openDialog.value = false
                                                dialogKey.value = null
                                                pendingAction.value = null
                                            }
                                        } else {
                                            key.action()
                                            if (action != null) {
                                                viewModel.executeAction(action, context)
                                            }
                                            openDialog.value = false
                                            dialogKey.value = null
                                            pendingAction.value = null
                                        }
                                    }

                                    else                -> {
                                        openDialog.value = false
                                        dialogKey.value = null
                                        pendingAction.value = null
                                    }
                                }
                            },
                            onDismiss = {
                                pendingAction.value = null
                                dialogKey.value = null
                                openDialog.value = false
                            }
                        )

                        else                -> {}
                    }
                }
            }
        }
    }
}
