package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.security.Permissions
import com.example.ui.theme.SiteProgressThemeTokens
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel

@Composable
fun MoreTab(
    state: MainUiState,
    viewModel: MainViewModel,
    onNavigateToChat: () -> Unit,
    onOpenAi: () -> Unit,
    onSignOut: () -> Unit,
    onLinkGoogle: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val brand = SiteProgressThemeTokens.colors
    val canAccessChat = Permissions.canAccessConsultantChat(state.currentRole, viewModel.actorEmail)
    val isContractorScoped = Permissions.isContractorScoped(state.currentRole, viewModel.actorEmail)

    SettingsTab(
        state = state,
        viewModel = viewModel,
        onSignOut = onSignOut,
        onLinkGoogle = onLinkGoogle,
        headerContent = if (isContractorScoped) {
            null
        } else {
            {
                Card(
                    colors = CardDefaults.cardColors(containerColor = scheme.surface),
                    border = BorderStroke(if (brand.isHighContrast) 2.dp else 1.dp, scheme.outline),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("more_services_center_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "مركز الخدمات الإضافية والمزيد",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        if (canAccessChat) {
                            OutlinedButton(
                                onClick = onNavigateToChat,
                                modifier = Modifier.fillMaxWidth().testTag("more_chat_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = brand.gold)
                                Spacer(Modifier.width(8.dp))
                                Text("محادثة الاستشاريين والفريق الهندسي", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (state.modules.aiEnabled) {
                            OutlinedButton(
                                onClick = onOpenAi,
                                modifier = Modifier.fillMaxWidth().testTag("more_ai_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = brand.subgradeBlue)
                                Spacer(Modifier.width(8.dp))
                                Text("المساعد الذكي (Gemini AI Logic)", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    )
}
