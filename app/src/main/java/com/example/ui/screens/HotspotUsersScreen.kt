package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.HotspotUserCard
import com.example.ui.theme.*
import com.example.viewmodel.MikroTikViewModel
import com.example.viewmodel.UserFilter

@Composable
fun HotspotUsersScreen(
    viewModel: MikroTikViewModel,
    modifier: Modifier = Modifier
) {
    val filteredUsers by viewModel.filteredUsers.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentFilter by viewModel.userFilter.collectAsState()
    val selectedProfileFilter by viewModel.selectedProfileFilter.collectAsState()
    val profiles by viewModel.profiles.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkNavyBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.openAddUserDialog() },
                containerColor = NeonCyan,
                contentColor = DarkNavyBackground,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .padding(bottom = 70.dp)
                    .testTag("add_user_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "إضافة عميل")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "إضافة عميل", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_search_input"),
                placeholder = {
                    Text("بحث باسم العميل، الملاحظة، أو الماك...", color = TextMuted, fontSize = 13.sp)
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = TextSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "مسح", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = DarkNavyCard,
                    unfocusedContainerColor = DarkNavyCard,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = BorderSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Status Filter Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = currentFilter == UserFilter.ALL,
                    onClick = { viewModel.setUserFilter(UserFilter.ALL) },
                    label = { Text("الكل", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan
                    ),
                    modifier = Modifier.testTag("filter_all")
                )
                FilterChip(
                    selected = currentFilter == UserFilter.ACTIVE,
                    onClick = { viewModel.setUserFilter(UserFilter.ACTIVE) },
                    label = { Text("النشطون", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TechGreen.copy(alpha = 0.2f),
                        selectedLabelColor = TechGreen
                    ),
                    modifier = Modifier.testTag("filter_active")
                )
                FilterChip(
                    selected = currentFilter == UserFilter.DISABLED,
                    onClick = { viewModel.setUserFilter(UserFilter.DISABLED) },
                    label = { Text("معطل", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DangerRed.copy(alpha = 0.2f),
                        selectedLabelColor = DangerRed
                    ),
                    modifier = Modifier.testTag("filter_disabled")
                )
                FilterChip(
                    selected = currentFilter == UserFilter.EXPIRED,
                    onClick = { viewModel.setUserFilter(UserFilter.EXPIRED) },
                    label = { Text("منتهي الباقة", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = WarningAmber.copy(alpha = 0.2f),
                        selectedLabelColor = WarningAmber
                    ),
                    modifier = Modifier.testTag("filter_expired")
                )
            }

            // Profile Filter Chips Row
            if (profiles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedProfileFilter == null,
                            onClick = { viewModel.setProfileFilter(null) },
                            label = { Text("كل السرعات", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricBlue
                            )
                        )
                    }
                    items(profiles) { profile ->
                        FilterChip(
                            selected = selectedProfileFilter == profile.name,
                            onClick = {
                                viewModel.setProfileFilter(if (selectedProfileFilter == profile.name) null else profile.name)
                            },
                            label = { Text("${profile.name} (${profile.rateLimit})", fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricBlue
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Users count label
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "عدد العملاء: ${filteredUsers.size}",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Users list
            if (filteredUsers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PersonOff,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "لا يوجد عملاء يطابقون شروط البحث",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { viewModel.openAddUserDialog() },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DarkNavyBackground)
                        ) {
                            Text("إضافة أول عميل الآن")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 140.dp)
                ) {
                    items(filteredUsers, key = { it.id.ifEmpty { it.name } }) { user ->
                        HotspotUserCard(
                            user = user,
                            onClick = {
                                viewModel.openUserDetail(user)
                            },
                            onToggleDisabled = {
                                viewModel.toggleUserDisabled(user.id, user.disabled)
                            },
                            onEdit = {
                                viewModel.openEditUserDialog(user)
                            },
                            onResetCounters = {
                                viewModel.resetUserCounters(user.id, user.name)
                            },
                            onUnbindMac = {
                                viewModel.unbindUserMac(user.id, user.name)
                            },
                            onDelete = {
                                viewModel.deleteUser(user.id, user.name)
                            }
                        )
                    }
                }
            }
        }
    }
}
