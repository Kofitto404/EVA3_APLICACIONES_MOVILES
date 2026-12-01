package com.example.panalsuite.ui.home


import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.panalsuite.R
import com.example.panalsuite.model.Permissions
import com.example.panalsuite.model.Role
import com.example.panalsuite.model.Ticket
import com.example.panalsuite.model.TicketFilters
import com.example.panalsuite.model.User
import com.example.panalsuite.repository.Session
import com.example.panalsuite.repository.TicketRepository
import com.example.panalsuite.ui.admin.AdminScreen
import com.example.panalsuite.ui.components.HoneyLight
import com.example.panalsuite.ui.components.Ink
import com.example.panalsuite.ui.components.TicketCard
import com.example.panalsuite.ui.management.ManagementDashboardScreen
import com.example.panalsuite.ui.management.ManagementSummaryScreen
import com.example.panalsuite.ui.teams.TeamsScreen
import com.example.panalsuite.ui.theme.PanalSuiteTheme
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onLogoutClick: () -> Unit,
    onDrawerNavigate: (route: String) -> Unit = {},
    onNewTicketClick: () -> Unit = {},
    onTicketClick: (ticketId: Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val user = Session.currentUser ?: return
    val tabs = remember(user.role) { user.role.bottomTabs() }
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var filters by rememberSaveable(stateSaver = TicketFiltersSaver) { mutableStateOf(TicketFilters()) }

    ModalNavigationDrawer(
        modifier = modifier,
        drawerState = drawerState,
        drawerContent = {
            HomeDrawerContent(
                user = user,
                onItemClick = { item ->
                    scope.launch { drawerState.close() }
                    onDrawerNavigate(item.route)
                },
                onLogoutClick = {
                    scope.launch { drawerState.close() }
                    onLogoutClick()
                }
            )
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedIndex == index,
                            onClick = { selectedIndex = index },
                            icon = { Icon(imageVector = tab.icon, contentDescription = null) },
                            label = { Text(text = stringResource(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            // El home dibuja su hero bajo la barra de estado; el resto de pestanas respeta el inset
            val layoutDirection = LocalLayoutDirection.current
            val heroTab = when (tabs[selectedIndex].type) {
                TabType.HOME, TabType.TICKETS, TabType.PROFILE -> true
                else -> false
            }
            Box(
                modifier = Modifier.padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                    top = if (heroTab) 0.dp else innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding()
                )
            ) {
                when (tabs[selectedIndex].type) {
                    TabType.HOME -> when (user.role) {
                        Role.Supervisor -> SupervisorHomeContent(
                            user = user,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onTicketClick = onTicketClick,
                            filters = filters,
                            onFiltersChange = { filters = it }
                        )

                        Role.Management -> ManagementDashboardScreen(
                            user = user,
                            onMenuClick = { scope.launch { drawerState.open() } }
                        )
                        else -> HomeContent(
                            user = user,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onNewTicketClick = onNewTicketClick,
                            onTicketClick = onTicketClick,
                            filters = filters,
                            onFiltersChange = { filters = it }
                        )
                    }
                    TabType.TICKETS -> TicketsContent(
                        user = user,
                        filters = filters,
                        onFiltersChange = { filters = it },
                        onTicketClick = onTicketClick
                    )
                    TabType.TEAM -> TeamsScreen(user = user)
                    TabType.SUMMARY -> ManagementSummaryScreen(user = user)
                    TabType.ADMIN -> AdminScreen(user = user)
                    TabType.OTHER -> PlaceholderContent(tabs[selectedIndex])
                    TabType.PROFILE -> ProfileContent(user, onLogoutClick)
                }
            }
        }
    }
}

@Composable
private fun HomeContent(
    user: User,
    onMenuClick: () -> Unit,
    onNewTicketClick: () -> Unit,
    onTicketClick: (Long) -> Unit,
    filters: TicketFilters,
    onFiltersChange: (TicketFilters) -> Unit
) {
    val isCommonUser = user.role == Role.CommonUser
    val canSeeAll = Permissions.ViewSystemTray in user.role.permits
    val searching = (isCommonUser || canSeeAll) && filters.isActive

    Box(modifier = Modifier.fillMaxSize()) {
        HoneyHomeLayout(
            name = user.name,
            role = user.role.name,
            onMenuClick = onMenuClick,
            // Deja espacio para que el boton flotante no tape el ultimo ticket
            bottomPadding = if (user.role == Role.CommonUser) 96.dp else 16.dp
        ) {
            TicketSearchBar(filters = filters, onFiltersChange = onFiltersChange)
            if (!searching && !canSeeAll) {
                PinnedTicketsCard(userId = user.idUser, onTicketClick = onTicketClick)
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle(
                    title = stringResource(
                        when {
                            searching -> R.string.home_search_results
                            canSeeAll -> R.string.home_all_tickets
                            else -> R.string.home_recent_tickets
                        }
                    ),
                    action = if (searching || canSeeAll) null else stringResource(R.string.home_see_all)
                )
                if (isCommonUser || canSeeAll) {
                    val shown = when {
                        canSeeAll && searching -> TicketRepository.searchAllTickets(user, filters)
                        canSeeAll -> TicketRepository.getAllTickets(user)
                        searching -> TicketRepository.searchTicketsByUser(user.idUser, filters)
                        else -> TicketRepository.getTicketsByUser(user.idUser).take(3)
                    }
                    if (shown.isEmpty()) {
                        EmptyStateText(
                            text = stringResource(
                                when {
                                    searching -> R.string.tickets_no_results
                                    canSeeAll -> R.string.tickets_empty_all
                                    else -> R.string.tickets_empty
                                }
                            )
                        )
                    } else {
                        shown.forEach { ticket ->
                            TicketCard(ticket = ticket, onClick = { onTicketClick(ticket.idTicket) })
                        }
                    }
                } else {
                    TicketCard()
                }
            }
        }

        if (user.role == Role.CommonUser) {
            NewTicketButton(
                onClick = onNewTicketClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp)
            )
        }
    }
}

@Composable
private fun PinnedTicketsCard(userId: Long, onTicketClick: (Long) -> Unit) {
    val pinnedTickets = TicketRepository.getPinnedTicketsByUser(userId)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.home_pinned_tickets),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            if (pinnedTickets.isEmpty()) {
                Text(
                    text = stringResource(R.string.home_pinned_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                pinnedTickets.forEach { ticket ->
                    PinnedTicketRow(ticket = ticket, onClick = { onTicketClick(ticket.idTicket) })
                }
            }
        }
    }
}

@Composable
private fun PinnedTicketRow(ticket: Ticket, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.ticket_number_format, ticket.idTicket),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = ticket.title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = ticket.priority.priorityName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun EmptyStateText(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// "ViewSystemTray" -> "View System Tray"
private fun String.splitCamelCase(): String =
    replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PermissionsCard(role: Role) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = stringResource(R.string.home_permissions_title, role.name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                role.permits.forEach { permission ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = permission.name.splitCamelCase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SectionTitle(title: String, action: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (action != null) {
            Text(
                text = action,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TicketsContent(
    user: User,
    filters: TicketFilters,
    onFiltersChange: (TicketFilters) -> Unit,
    onTicketClick: (Long) -> Unit
) {
    val isCommonUser = user.role == Role.CommonUser
    val tickets = if (isCommonUser) {
        TicketRepository.searchTicketsByUser(user.idUser, filters)
    } else {
        TicketRepository.searchTicketsAssignedTo(user.idUser, filters)
    }
    val resources = LocalResources.current

    HoneyPageLayout(
        heroContent = {
            PageTitle(
                title = stringResource(if (isCommonUser) R.string.tab_my_tickets else R.string.tab_assigned),
                subtitle = resources.getQuantityString(R.plurals.tickets_count, tickets.size, tickets.size)
            )
        }
    ) {
        TicketSearchBar(filters = filters, onFiltersChange = onFiltersChange)

        if (tickets.isEmpty()) {
            EmptyStateText(
                text = stringResource(
                    when {
                        filters.isActive -> R.string.tickets_no_results
                        isCommonUser -> R.string.tickets_empty
                        else -> R.string.tickets_assigned_empty
                    }
                )
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tickets.forEach { ticket ->
                    TicketCard(ticket = ticket, onClick = { onTicketClick(ticket.idTicket) })
                }
            }
        }
    }
}

@Composable
private fun PlaceholderContent(tab: BottomTab) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(tab.label),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Construction,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.home_wip),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileContent(user: User, onLogoutClick: () -> Unit) {
    HoneyPageLayout(
        heroContent = { ProfileHero(user = user) },
        content = {
            PermissionsCard(role = user.role)
            LogoutButton(onClick = onLogoutClick)
        }
    )
}

@Composable
private fun ProfileHero(user: User) {
    val initials = listOf(user.name, user.lastName)
        .mapNotNull { name -> name.firstOrNull() }
        .joinToString(separator = "")
        .uppercase()
    val fullName = user.name + " " + user.lastName

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HexAvatar(initials = initials)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = fullName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = user.email,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        RoleChip(text = user.role.name)
    }
}

// Pildora con borde tinta: la contraparte "suave" del boton principal
@Composable
private fun LogoutButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.5.dp, Ink),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink)
    ) {
        Icon(imageVector = Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.home_logout),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun NewTicketButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    // Mismo boton tinta en pildora del login
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = HoneyLight),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
    ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.home_new_ticket),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    PanalSuiteTheme {
        HomeScreen(onLogoutClick = {})
    }
}