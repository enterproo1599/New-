package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChainageEngine
import com.example.domain.security.Permissions
import com.example.ui.theme.SiteProgressThemeTokens
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun AiAssistantTab(
    state: MainUiState,
    viewModel: MainViewModel
) {
    val scheme = MaterialTheme.colorScheme
    val brand = SiteProgressThemeTokens.colors
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    val allowProposals = Permissions.canUseAiActionProposals(state.currentRole, viewModel.actorEmail)
    val isContractor = Permissions.isContractorScoped(state.currentRole, viewModel.actorEmail)

    val quickPrompts = remember(allowProposals, isContractor) {
        if (allowProposals) {
            listOf(
                "لخص لي الموقف التنفيذي للمشروع",
                "اشرح خطوات استلام طبقة الأساس والفرمة",
                "احسب كمية الأسفلت لطريق 1 كم عرض 10م",
                "صغ لي رسالة رسمية للاستشاري",
                "ضيف قطاع فرمة على SR10 من 0+500 لـ 1+200 لشركة الخليج"
            )
        } else {
            listOf(
                "لخص لي الموقف التنفيذي لشركتي فقط",
                "ما هي طلبات الفحص المعلقة لشركتي؟",
                "اشرح خطوات استلام طبقة الأساس والفرمة",
                "صغ لي رسالة رسمية للاستشاري"
            )
        }
    }

    LaunchedEffect(state.aiMessages.size, state.aiLoading) {
        if (state.aiMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.aiMessages.size - 1)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = scheme.surface,
                border = BorderStroke(if (brand.isHighContrast) 2.dp else 1.dp, scheme.outline),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = scheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer
                                )
                            }
                        }
                        Column {
                            Text(
                                "المساعد الذكي AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (isContractor) "استفسار وقراءة فقط عن شركتك (بدون تعديل بيانات)"
                                else "اسألني في أي موضوع عام أو هندسي أو عن مشروعك",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }

                    if (state.aiMessages.isNotEmpty()) {
                        TextButton(
                            onClick = { viewModel.clearAiChat() },
                            modifier = Modifier.testTag("ai_clear_chat_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "محادثة جديدة", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("جديد")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickPrompts.forEach { suggestion ->
                    FilterChip(
                        selected = false,
                        onClick = { input = suggestion },
                        label = { Text(suggestion, maxLines = 1) }
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.aiMessages.isEmpty() && !state.aiLoading) {
                    item(key = "ai_empty_welcome") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = scheme.surfaceVariant),
                            border = BorderStroke(if (brand.isHighContrast) 2.dp else 1.dp, scheme.outline),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    if (isContractor) "مرحباً بك في مساعد الاستفسارات لشركتك"
                                    else "مرحباً بك في مساحة الذكاء الاصطناعي الحرة",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (isContractor) {
                                        "اسألني عن نسب تنفيذ شركتك وطلبات الفحص أو المواصفات الهندسية فقط — الإضافة أو التعديل على المشروع غير متاح من هنا."
                                    } else {
                                        "اكتب أي سؤال أو موضوع تريد مناقشته هنا — مواصفات هندسية، حساب كميات، خطابات رسمية، مشاكل موقع، أو استفسارات عامة — وسأرد عليك فوراً."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = state.aiMessages,
                    key = { index, pair -> "${index}_${pair.first}_${pair.second.hashCode()}" }
                ) { _, (sender, msg) ->
                    val isUser = sender == "أنت"
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            color = if (isUser) scheme.primaryContainer else scheme.surface,
                            border = BorderStroke(
                                if (brand.isHighContrast) 1.5.dp else 1.dp,
                                if (isUser) scheme.primary else scheme.outline
                            ),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isUser) 16.dp else 4.dp,
                                bottomEnd = if (isUser) 4.dp else 16.dp
                            ),
                            modifier = Modifier.widthIn(max = 560.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = sender,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUser) scheme.onPrimaryContainer else scheme.primary
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) scheme.onPrimaryContainer else scheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (state.aiLoading) {
                    item(key = "ai_loading_indicator") {
                        Surface(
                            color = scheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, scheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("جاري التفكير وكتابة الرد...")
                            }
                        }
                    }
                }

                state.aiError?.let { err ->
                    item(key = "ai_error_banner") {
                        Surface(
                            color = scheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "❌ $err",
                                color = scheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            if (allowProposals) {
                state.aiProposal?.let { prop ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = brand.gravel2Emerald.copy(alpha = 0.12f)),
                        border = BorderStroke(1.5.dp, brand.gravel2Emerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "إجراء مقترح جاهز للتنفيذ (${prop.actionType})",
                                fontWeight = FontWeight.Bold,
                                color = brand.gravel2Emerald
                            )
                            Text("الطريق: ${prop.assetCode} | الشركة: ${prop.companyName} | البند: ${prop.workItemKey}")
                            Text("المحطات: ${ChainageEngine.formatMetersToChainage(prop.fromM.toLong())} → ${ChainageEngine.formatMetersToChainage(prop.toM.toLong())}")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.applyAiProposal(prop) },
                                    modifier = Modifier.testTag("apply_ai_proposal_button")
                                ) {
                                    Text("تنفيذ وحفظ تلقائي")
                                }
                                TextButton(onClick = { viewModel.dismissAiProposal() }) {
                                    Text("تجاهل")
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = scheme.surface,
                border = BorderStroke(if (brand.isHighContrast) 2.dp else 1.dp, scheme.outline),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("اسأل الذكاء الاصطناعي في أي شيء...") },
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_tab_input")
                    )
                    IconButton(
                        onClick = {
                            val txt = input.trim()
                            if (txt.isNotBlank()) {
                                viewModel.askAi(txt)
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank() && !state.aiLoading,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                color = if (input.isNotBlank()) scheme.primary else scheme.surfaceVariant,
                                shape = CircleShape
                            )
                            .testTag("ai_tab_send_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "إرسال",
                            tint = if (input.isNotBlank()) scheme.onPrimary else scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
