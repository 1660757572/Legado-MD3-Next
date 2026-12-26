package io.legado.app.ui.book.knowledge

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.AppScaffold
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.progressIndicator.AppCircularProgressIndicator
import io.legado.app.ui.widget.components.text.AnimatedTextLine
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassMediumFlexibleTopAppBar
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarDefaults
import io.legado.app.ui.widget.components.topbar.TopBarNavigationButton
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookRelationDetailScreen(
    state: RelationDetailUiState,
    onIntent: (RelationDetailIntent) -> Unit,
    effects: Flow<RelationDetailEffect>,
    onBack: () -> Unit,
) {
    val scrollBehavior = GlassTopAppBarDefaults.defaultScrollBehavior()
    val context = LocalContext.current

    LaunchedEffect(effects) {
        effects.collectLatest { effect ->
            when (effect) {
                is RelationDetailEffect.ShowToast -> context.toastOnUi(effect.message)
                RelationDetailEffect.NavigateBack -> onBack()
            }
        }
    }

    AppScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            GlassMediumFlexibleTopAppBar(
                title = stringResource(R.string.relation_detail),
                navigationIcon = {
                    TopBarNavigationButton(onClick = onBack)
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                AppCircularProgressIndicator()
            }

            state.relation == null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedTextLine(
                    text = stringResource(R.string.relation_not_found),
                    style = LegadoTheme.typography.bodyMedium,
                    color = LegadoTheme.colorScheme.onSurfaceVariant,
                )
            }

            else -> {
                val relation = state.relation ?: return@AppScaffold
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = paddingValues.calculateTopPadding() + 8.dp,
                        bottom = paddingValues.calculateBottomPadding() + 32.dp,
                    ),
                ) {
                    item(key = relation.id) {
                        RelationEditorCard(
                            relation = relation,
                            isSaving = state.isSaving,
                            onIntent = { intent ->
                                when (intent) {
                                    is CharacterNetworkIntent.SetRelationType ->
                                        onIntent(RelationDetailIntent.SetRelationType(intent.value))

                                    is CharacterNetworkIntent.SetRelationSummary ->
                                        onIntent(RelationDetailIntent.SetRelationSummary(intent.value))

                                    is CharacterNetworkIntent.SetRelationAttitude ->
                                        onIntent(RelationDetailIntent.SetRelationAttitude(intent.value))

                                    is CharacterNetworkIntent.SaveRelation ->
                                        if (intent.relationId == relation.id) {
                                            onIntent(RelationDetailIntent.Save)
                                        }

                                    is CharacterNetworkIntent.DeleteRelation ->
                                        if (intent.relationId == relation.id) {
                                            onIntent(RelationDetailIntent.Delete)
                                        }

                                    else -> Unit
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}