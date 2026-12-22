package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GarageRepository
import com.example.data.bikeRoster
import com.example.model.BikeModel
import com.example.model.WeaponType
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DarkAsphalt
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.RetroPanel
import com.example.ui.theme.RetroYellow

@Composable
fun GarageScreen(
    garageRepo: GarageRepository,
    onBackToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile by garageRepo.profile.collectAsState()
    val unlockedBikes by garageRepo.unlockedBikesFlow.collectAsState()
    val unlockedWeapons by garageRepo.unlockedWeaponsFlow.collectAsState()
    var selectedTab by remember { mutableStateOf("BIKES") } // BIKES, WEAPONS, TUNING
    var editingName by remember { mutableStateOf(profile.playerName) }
    var showNameDialog by remember { mutableStateOf(false) }

    BackHandler { onBackToMenu() }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = RetroPanel,
            title = { Text("Nama Pembalap", color = NeonOrange, fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = editingName,
                    onValueChange = { if (it.length <= 16) editingName = it },
                    singleLine = true,
                    label = { Text("Nama (maks. 16 karakter)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = CyberCyan,
                        unfocusedLabelColor = Color.Gray,
                        cursorColor = CyberCyan
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("garage_name_field")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = editingName.trim()
                        if (trimmed.isNotEmpty()) {
                            garageRepo.savePlayerName(trimmed)
                            editingName = trimmed
                            showNameDialog = false
                        }
                    },
                    enabled = editingName.trim().isNotEmpty()
                ) { Text("SIMPAN", color = CyberCyan, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    editingName = profile.playerName
                    showNameDialog = false
                }) { Text("BATAL", color = Color.LightGray) }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkAsphalt)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar with Cash & Back
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackToMenu, modifier = Modifier.testTag("garage_back_button")) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "GARASI & BENGKEL",
                        color = NeonOrange,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                // Cash Purse
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1E1B2E))
                        .border(1.5.dp, RetroYellow, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$${profile.cash}",
                        color = RetroYellow,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Player Profile Quick Card
            Card(
                colors = CardDefaults.cardColors(containerColor = RetroPanel),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        editingName = profile.playerName
                        showNameDialog = true
                    }
                    .testTag("garage_edit_name")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RIDER: ${profile.playerName}  ✎",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                editingName = profile.playerName
                                showNameDialog = true
                            }
                        )
                        Text(
                            text = "Menang: ${profile.careerWins} â€¢ KOs: ${profile.careerKOs}",
                            color = CyberCyan,
                            fontSize = 12.sp
                        )
                    }

                    // CRT Filter toggle
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "CRT 90s", color = Color.Gray, fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(
                            checked = profile.crtFilterEnabled,
                            onCheckedChange = { garageRepo.toggleCrtFilter() },
                            colors = SwitchDefaults.colors(checkedThumbColor = NeonOrange)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Navigation Tabs: BIKES, WEAPONS, UPGRADES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TabButton(
                    title = "MOTOR",
                    isSelected = selectedTab == "BIKES",
                    onClick = { selectedTab = "BIKES" },
                    modifier = Modifier.weight(1f)
                )
                TabButton(
                    title = "SENJATA",
                    isSelected = selectedTab == "WEAPONS",
                    onClick = { selectedTab = "WEAPONS" },
                    modifier = Modifier.weight(1f)
                )
                TabButton(
                    title = "TUNING UPGRADE",
                    isSelected = selectedTab == "TUNING",
                    onClick = { selectedTab = "TUNING" },
                    modifier = Modifier.weight(1.2f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tab Content
            when (selectedTab) {
                "BIKES" -> BikesTabContent(garageRepo = garageRepo, unlockedBikes = unlockedBikes, profile = profile)
                "WEAPONS" -> WeaponsTabContent(garageRepo = garageRepo, unlockedWeapons = unlockedWeapons, selectedWeapon = profile.selectedWeapon, cash = profile.cash)
                "TUNING" -> TuningTabContent(garageRepo = garageRepo, profile = profile)
            }
        }

    }
}

@Composable
private fun TabButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) NeonOrange else RetroPanel)
            .border(1.dp, if (isSelected) Color.White else Color.DarkGray, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) Color.Black else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun BikesTabContent(
    garageRepo: GarageRepository,
    unlockedBikes: Set<String>,
    profile: com.example.data.PlayerProfile
) {
    val selectedBikeId = profile.selectedBikeId
    val cash = profile.cash
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(bikeRoster) { bike ->
            val isUnlocked = unlockedBikes.contains(bike.id)
            val isSelected = bike.id == selectedBikeId
            val tunedSpeed = GarageRepository.effectiveTopSpeed(bike, profile).toInt()
            val speedBonus = tunedSpeed - bike.baseTopSpeed.toInt()
            val tunedAccel = GarageRepository.effectiveAccel(bike, profile).toInt()
            val tunedArmor = GarageRepository.effectiveBikeDurability(bike, profile).toInt()
            val tunedHandling = GarageRepository.effectiveHandlingScore(bike, profile)
            val tunedGrip = GarageRepository.effectiveGripScore(bike, profile)
            val baseHandlingScore = (1.68f * bike.baseHandling * 40f).toInt()
            val baseGripCoeff = (0.35f / bike.baseGrip).coerceAtLeast(0.08f)
            val baseGripScore = (((1f - baseGripCoeff / 0.42f) * 100f).toInt()).coerceIn(20, 99)

            Card(
                colors = CardDefaults.cardColors(containerColor = RetroPanel),
                border = androidx.compose.foundation.BorderStroke(
                    1.5.dp,
                    if (isSelected) NeonOrange else if (isUnlocked) CyberCyan else Color.DarkGray
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(bike.color))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = bike.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "${bike.engineCc}cc",
                            color = NeonAmber,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Text(
                        text = bike.desc,
                        color = Color.Gray,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Stats progress
                    if (isSelected) {
                        StatRow(
                            label = "Top Speed",
                            ratio = tunedSpeed / 345f,
                            value = if (speedBonus > 0) "$tunedSpeed km/h (+$speedBonus)" else "$tunedSpeed km/h"
                        )
                        StatRow(label = "Akselerasi", ratio = tunedAccel / 120f, value = "$tunedAccel")
                        StatRow(label = "Handling & Belok", ratio = tunedHandling / 115f, value = "$tunedHandling")
                        StatRow(label = "Grip Tikungan", ratio = tunedGrip / 100f, value = "${tunedGrip}%")
                        StatRow(label = "Bodi / Armor", ratio = tunedArmor / 245f, value = "$tunedArmor")
                    } else {
                        StatRow(label = "Top Speed", ratio = bike.baseTopSpeed / 345f, value = "${bike.baseTopSpeed.toInt()} km/h")
                        StatRow(label = "Akselerasi", ratio = bike.baseAccel / 120f, value = "${bike.baseAccel.toInt()}")
                        StatRow(label = "Handling & Belok", ratio = baseHandlingScore / 115f, value = "$baseHandlingScore")
                        StatRow(label = "Grip Tikungan", ratio = baseGripScore / 100f, value = "${baseGripScore}%")
                        StatRow(label = "Bodi / Armor", ratio = bike.baseArmor / 150f, value = "${bike.baseArmor.toInt()}")
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Action: Select or Buy
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(HealthGreen)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "SEDANG DIGUNAKAN", color = Color.Black, fontWeight = FontWeight.Black)
                        }
                    } else if (isUnlocked) {
                        Button(
                            onClick = { garageRepo.selectBike(bike.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(text = "PAKAI MOTOR INI", color = Color.Black, fontWeight = FontWeight.Black)
                        }
                    } else {
                        Button(
                            onClick = { garageRepo.buyBike(bike) },
                            enabled = cash >= bike.price,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonOrange),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = "Lock", tint = Color.Black, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "BELI ($${bike.price})", color = Color.Black, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponsTabContent(garageRepo: GarageRepository, unlockedWeapons: Set<String>, selectedWeapon: WeaponType, cash: Int) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(WeaponType.values().toList()) { weapon ->
            val isUnlocked = unlockedWeapons.contains(weapon.name)
            val isSelected = weapon == selectedWeapon

            Card(
                colors = CardDefaults.cardColors(containerColor = RetroPanel),
                border = androidx.compose.foundation.BorderStroke(
                    1.5.dp,
                    if (isSelected) NeonOrange else Color.DarkGray
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = weapon.displayName,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = if (weapon.price == 0) "GRATIS" else "$${weapon.price}",
                            color = RetroYellow,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    StatRow(label = "Damage Serangan", ratio = weapon.damage / 50f, value = "${weapon.damage.toInt()} DMG")
                    StatRow(label = "Jangkauan Pukulan", ratio = weapon.range / 2f, value = "${weapon.range}x")
                    StatRow(label = "Daya Terpental (Knockback)", ratio = weapon.knockback / 2.5f, value = "${weapon.knockback}x")

                    Spacer(modifier = Modifier.height(10.dp))

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(HealthGreen)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "SENJATA AKTIF", color = Color.Black, fontWeight = FontWeight.Black)
                        }
                    } else if (isUnlocked) {
                        Button(
                            onClick = { garageRepo.selectWeapon(weapon) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(text = "EQUIP SENJATA", color = Color.Black, fontWeight = FontWeight.Black)
                        }
                    } else {
                        Button(
                            onClick = { garageRepo.buyWeapon(weapon) },
                            enabled = cash >= weapon.price,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonOrange),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(text = "BELI SENJATA ($${weapon.price})", color = Color.Black, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TuningTabContent(garageRepo: GarageRepository, profile: com.example.data.PlayerProfile) {
    val activeBike = GarageRepository.findBike(profile.selectedBikeId)
    val effSpeed = GarageRepository.effectiveTopSpeed(activeBike, profile).toInt()
    val effAccel = GarageRepository.effectiveAccel(activeBike, profile).toInt()
    val effHandling = GarageRepository.effectiveHandlingScore(activeBike, profile)
    val effGrip = GarageRepository.effectiveGripScore(activeBike, profile)
    val effBrake = GarageRepository.effectiveBrakeDecel(activeBike, profile).toInt()
    val effRiderHp = GarageRepository.effectiveRiderHealth(activeBike, profile).toInt()
    val effBikeArmor = GarageRepository.effectiveBikeDurability(activeBike, profile).toInt()
    val nitroSec = GarageRepository.effectiveNitroDurationSec(profile)

    val engCost = GarageRepository.upgradeCostForLevel(profile.engineLevel)
    val gearCost = GarageRepository.upgradeCostForLevel(profile.gearboxLevel)
    val handCost = GarageRepository.upgradeCostForLevel(profile.handlingLevel)
    val gripCost = GarageRepository.upgradeCostForLevel(profile.tireGripLevel)
    val armCost = GarageRepository.upgradeCostForLevel(profile.armorLevel)
    val nosCost = GarageRepository.upgradeCostForLevel(profile.nitroLevel)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1E2B)),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, CyberCyan.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AKTIF: ${activeBike.name.uppercase()}",
                        color = CyberCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "${activeBike.engineCc}cc",
                        color = NeonAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Top: $effSpeed km/h", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Accel: $effAccel", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(text = "NOS: ${String.format("%.1f", nitroSec)}s", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Handling: $effHandling", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Grip: ${effGrip}%", color = HealthGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(text = "Brake: $effBrake", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(text = "HP/Arm: $effRiderHp/$effBikeArmor", color = NeonOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Text(
            text = "UPGRADE KOMPONEN MOTOR (Biaya Berjenjang per Level)",
            color = Color.Gray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        UpgradeCard(
            title = "Peningkatan Mesin (Engine Tuning)",
            sub = "Menaikkan top speed puncak dan tenaga putaran atas",
            deltaHint = "+12 km/h Top Speed • +4.5 Akselerasi",
            level = profile.engineLevel,
            cost = engCost,
            onUpgrade = { garageRepo.upgradeStat("ENGINE") },
            canAfford = engCost > 0 && profile.cash >= engCost,
            tag = "upgrade_engine_button"
        )

        UpgradeCard(
            title = "Gearbox & Rantai Akselerasi",
            sub = "Memperkuat akselerasi tarikan awal dan keluar tikungan",
            deltaHint = "+7.5 Akselerasi • +4.5% Torsi Keluar Tikungan",
            level = profile.gearboxLevel,
            cost = gearCost,
            onUpgrade = { garageRepo.upgradeStat("GEARBOX") },
            canAfford = gearCost > 0 && profile.cash >= gearCost,
            tag = "upgrade_gearbox_button"
        )

        UpgradeCard(
            title = "Handling & Suspensi Balap",
            sub = "Respons belok lebih tajam, rebah cepat & redam guncangan",
            deltaHint = "+8 Handling • Belok & Rebah Lebih Cepat • Suspensi Stabil",
            level = profile.handlingLevel,
            cost = handCost,
            onUpgrade = { garageRepo.upgradeStat("HANDLING") },
            canAfford = handCost > 0 && profile.cash >= handCost,
            tag = "upgrade_handling_button"
        )

        UpgradeCard(
            title = "Ban Slick & Grip Tikungan",
            sub = "Menahan gaya sentrifugal, rem lebih pakem & tahan selip rumput",
            deltaHint = "+11% Grip Tikungan • +18 Rem • Tahan Rumput & Genangan",
            level = profile.tireGripLevel,
            cost = gripCost,
            onUpgrade = { garageRepo.upgradeStat("TIRE_GRIP") },
            canAfford = gripCost > 0 && profile.cash >= gripCost,
            tag = "upgrade_tire_grip_button"
        )

        UpgradeCard(
            title = "Armor Rangka & Rompi Besi",
            sub = "Tahan tendangan, rantai musuh, serta benturan lalu lintas",
            deltaHint = "+18 HP • +22 Armor • -8% Damage Duel & Tabrakan",
            level = profile.armorLevel,
            cost = armCost,
            onUpgrade = { garageRepo.upgradeStat("ARMOR") },
            canAfford = armCost > 0 && profile.cash >= armCost,
            tag = "upgrade_armor_button"
        )

        UpgradeCard(
            title = "Kapasitas Tabung Nitro NOS",
            sub = "Durasi semburan turbo lebih lama, isi ulang & tarikan instan",
            deltaHint = "+Durasi & Isi Ulang NOS • +8% Dorongan Turbo Instan",
            level = profile.nitroLevel,
            cost = nosCost,
            onUpgrade = { garageRepo.upgradeStat("NITRO") },
            canAfford = nosCost > 0 && profile.cash >= nosCost,
            tag = "upgrade_nitro_button"
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun UpgradeCard(
    title: String,
    sub: String,
    deltaHint: String,
    level: Int,
    cost: Int,
    onUpgrade: () -> Unit,
    canAfford: Boolean,
    tag: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = RetroPanel),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(text = sub, color = Color.Gray, fontSize = 11.sp)
                if (level < 5) {
                    Text(
                        text = "Lv.${level + 1}: $deltaHint",
                        color = CyberCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 1..5) {
                        Box(
                            modifier = Modifier
                                .size(18.dp, 8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (i <= level) NeonAmber else Color.DarkGray)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (level >= 5) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(HealthGreen)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(text = "MAX", color = Color.Black, fontWeight = FontWeight.Black)
                }
            } else {
                Button(
                    onClick = onUpgrade,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonOrange),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag(tag)
                ) {
                    Text(text = "UPGRADE ($$cost)", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, ratio: Float, value: String) {
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = Color.LightGray, fontSize = 11.sp)
            Text(text = value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = NeonOrange,
            trackColor = Color(0x55000000)
        )
    }
}
