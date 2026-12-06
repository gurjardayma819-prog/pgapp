package com.example.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.repository.AuthHelper
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.PinkContainer
import com.example.ui.theme.OnPinkContainer
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg

@Composable
fun AdminUsersScreen(
    usersState: UiState<List<UserAccount>>,
    currentAdminUid: String,
    isBusy: Boolean,
    onUpdateUser: (UserAccount, UserRole, AccountStatus) -> Unit
) {
    var query by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search users by name or email") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("users_search_input")
        )

        when (usersState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.ManageAccounts,
                        title = "Unable to load users",
                        subtitle = usersState.message
                    )
                }
            }
            is UiState.Success -> {
                val filtered = usersState.data.filter {
                    query.isBlank() ||
                        it.displayName.contains(query, ignoreCase = true) ||
                        it.email.contains(query, ignoreCase = true)
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.ManageAccounts,
                            title = "No signed-in users yet",
                            subtitle = "Users appear here automatically when they sign in with Google."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { user ->
                            val isSelfOrBootstrap = user.userId == currentAdminUid ||
                                user.email.equals(AuthHelper.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
                            val role = user.parsedRole()
                            val status = user.parsedStatus()

                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(user.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(
                                                text = role.name,
                                                containerColor = if (role == UserRole.ADMIN) PinkContainer else MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = if (role == UserRole.ADMIN) OnPinkContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            StatusPill(
                                                text = status.name,
                                                containerColor = if (status == AccountStatus.ACTIVE) StatusPaidBg else StatusPendingBg,
                                                contentColor = if (status == AccountStatus.ACTIVE) StatusPaid else StatusPending
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    if (isSelfOrBootstrap) {
                                        Text(
                                            text = "Primary PG Owner / Active Session",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FilterChip(
                                                selected = role == UserRole.ADMIN,
                                                enabled = !isBusy,
                                                onClick = {
                                                    val nextRole = if (role == UserRole.ADMIN) UserRole.STUDENT else UserRole.ADMIN
                                                    onUpdateUser(user, nextRole, status)
                                                },
                                                label = { Text(if (role == UserRole.ADMIN) "Demote to Student" else "Make Admin") },
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    val nextStatus = if (status == AccountStatus.ACTIVE) AccountStatus.SUSPENDED else AccountStatus.ACTIVE
                                                    onUpdateUser(user, role, nextStatus)
                                                },
                                                enabled = !isBusy,
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text(if (status == AccountStatus.ACTIVE) "Suspend" else "Activate")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
