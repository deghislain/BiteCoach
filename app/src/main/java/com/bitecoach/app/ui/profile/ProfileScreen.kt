package com.bitecoach.app.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bitecoach.domain.model.DietGoal
import com.bitecoach.domain.model.FamilyMember

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onSaved: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onSaved()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("My Profile") }) },
    ) { padding ->
        Column(
            modifier            = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(8.dp))

            // ── Basic info ────────────────────────────────────────────────
            OutlinedTextField(
                value         = uiState.name,
                onValueChange = viewModel::onNameChange,
                label         = { Text("Full name") },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value         = uiState.age,
                    onValueChange = viewModel::onAgeChange,
                    label         = { Text("Age") },
                    singleLine    = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier      = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value         = uiState.weight,
                    onValueChange = viewModel::onWeightChange,
                    label         = { Text("Weight (kg)") },
                    singleLine    = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier      = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value         = uiState.illnesses,
                onValueChange = viewModel::onIllnessesChange,
                label         = { Text("Known illnesses (optional, comma-separated)") },
                modifier      = Modifier.fillMaxWidth(),
                minLines      = 2,
            )

            // ── Diet goal ─────────────────────────────────────────────────
            Text("Diet goal", style = MaterialTheme.typography.titleSmall)
            DietGoal.entries.forEach { goal ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = uiState.dietGoal == goal,
                        onClick  = { viewModel.onDietGoalChange(goal) },
                    )
                    Text(
                        text     = goal.name.replace("_", " ").lowercase()
                            .replaceFirstChar { it.uppercase() },
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }

            // ── Family members ────────────────────────────────────────────
            Text("Family members (optional)", style = MaterialTheme.typography.titleSmall)
            uiState.familyMembers.forEachIndexed { index, member ->
                FamilyMemberRow(
                    member    = member,
                    onRemove  = { viewModel.removeFamilyMember(index) },
                    onUpdate  = { viewModel.updateFamilyMember(index, it) },
                )
            }
            OutlinedButton(
                onClick  = viewModel::addFamilyMember,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add family member")
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick  = viewModel::save,
                modifier = Modifier.fillMaxWidth(),
                enabled  = !uiState.isLoading && uiState.name.isNotBlank(),
            ) {
                if (uiState.isLoading) CircularProgressIndicator(Modifier.size(20.dp))
                else Text("Save profile")
            }

            uiState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FamilyMemberRow(
    member: FamilyMember,
    onRemove: () -> Unit,
    onUpdate: (FamilyMember) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier            = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment   = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value         = member.name,
                onValueChange = { onUpdate(member.copy(name = it)) },
                label         = { Text("Name") },
                singleLine    = true,
                modifier      = Modifier.weight(2f),
            )
            OutlinedTextField(
                value         = member.age.toString(),
                onValueChange = { onUpdate(member.copy(age = it.toIntOrNull() ?: 0)) },
                label         = { Text("Age") },
                singleLine    = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier      = Modifier.weight(1f),
            )
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Delete, contentDescription = "Remove member")
            }
        }
    }
}
