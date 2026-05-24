package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CartItemEntity
import com.example.data.OrderEntity
import com.example.data.PrescriptionEntity
import com.example.data.ProductEntity
import com.example.network.GeminiManager
import com.example.network.PrescriptionResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PharmacyApp(viewModel: PharmacyViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartCount = cartItems.sumOf { it.quantity }
    val selectedProductByDetails by viewModel.selectedProduct.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_scaffold"),
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("bottom_navigation_bar"),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                val screens = listOf(
                    Triple("catalog", "Каталог", Icons.Default.MedicalServices),
                    Triple("prescription", "ИИ-Рецепт", Icons.Default.DocumentScanner),
                    Triple("cart", "Корзина", Icons.Default.ShoppingCart),
                    Triple("orders", "Доставка", Icons.Default.LocalShipping),
                    Triple("profile", "Кабинет", Icons.Default.Person)
                )

                screens.forEach { (screen, label, icon) ->
                    val isSelected = currentScreen == screen
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { viewModel.navigateTo(screen) },
                        icon = {
                            BadgedBox(badge = {
                                if (screen == "cart" && cartCount > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text(
                                            text = cartCount.toString(),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            }
                        },
                        label = {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        alwaysShowLabel = true,
                        modifier = Modifier.testTag("nav_item_$screen")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (currentScreen) {
                "catalog" -> CatalogScreen(viewModel)
                "prescription" -> PrescriptionScreen(viewModel)
                "cart" -> CartScreen(viewModel)
                "orders" -> OrdersScreen(viewModel)
                "profile" -> ProfileScreen(viewModel)
            }
        }
    }

    // Product Detail Bottom Sheet/Dialog
    selectedProductByDetails?.let { product ->
        ProductDetailsDialog(product = product, onDismiss = { viewModel.selectProduct(null) }) {
            viewModel.addToCart(product)
            viewModel.selectProduct(null)
        }
    }
}

// ==========================================
// CATALOG SCREEN
// ==========================================
@Composable
fun CatalogScreen(viewModel: PharmacyViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()

    val categories = listOf("Все", "Обезболивающие", "Простуда и грипп", "Антибиотики", "Аллергия", "Витамины и БАД", "Сердечные")

    Column(modifier = Modifier.fillMaxSize()) {
        // High fidelity medical care header banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocalPharmacy,
                            contentDescription = "Logo",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Аптека Экспресс",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stars,
                                contentDescription = "Points",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ИИ-Рецепт 24/7",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.changeSearchQuery(it) },
                    placeholder = { Text("Поиск лекарств, веществ или симптомов...", color = Color.Gray, fontSize = 14.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(12.dp))
                        .testTag("catalog_search_input"),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.Gray) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.changeSearchQuery("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.Gray)
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        }

        // Horizontal Category Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 16.dp)
                .testTag("categories_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(categories) { category ->
                val isSelected = selectedCategory == category
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .clickable { viewModel.changeCategory(category) }
                        .testTag("category_chip_$category")
                ) {
                    Text(
                        text = category,
                        fontSize = 13.sp,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Medications List
        if (products.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = "Empty list",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Товары не найдены",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Измените поисковый запрос или выберите другую категорию.",
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .testTag("medication_list"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(products) { product ->
                    MedicationCard(product = product, onSelect = { viewModel.selectProduct(product) }) {
                        viewModel.addToCart(product)
                    }
                }
            }
        }
    }
}

@Composable
fun MedicationCard(product: ProductEntity, onSelect: () -> Unit, onAddToCart: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clickable { onSelect() }
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Medicine graphic mock box
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (product.category) {
                        "Обезболивающие" -> Icons.Default.HealthAndSafety
                        "Простуда и грипп" -> Icons.Default.Thermostat
                        "Антибиотики" -> Icons.Default.MedicalServices
                        "Аллергия" -> Icons.Default.Healing
                        "Витамины и БАД" -> Icons.Default.Spa
                        "Сердечные" -> Icons.Default.Favorite
                        else -> Icons.Default.Medication
                    },
                    contentDescription = "Med",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Действующее вещество:\n${product.activeIngredient}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline,
                    lineHeight = 15.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                // Prescription Badge
                if (product.isPrescriptionRequired) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "Prescription",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "НУЖЕН РЕЦЕПТ",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "OTC",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "БЕЗ РЕЦЕПТА",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${product.price.toInt()} ₽",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                IconButton(
                    onClick = { onAddToCart() },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("add_to_cart_btn_${product.id}")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

// ==========================================
// AI PRESCRIPTION SCANNER SCREEN
// ==========================================
@Composable
fun PrescriptionScreen(viewModel: PharmacyViewModel) {
    val text by viewModel.prescriptionText.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzing.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastAnalysisResult.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()

    val isConfigured = GeminiManager.isApiKeyConfigured()

    val samplePrescriptions = listOf(
        Pair("Ибупрофен 400", "Рецепт врача: Иванов М.С.\nПринимать Ибупрофен 400мг по 1 таб 3 раза в день после еды при сильных болях.\nКурс: 5 дней.\nВрач-терапевт Карпова О.Н., печать верифицирована."),
        Pair("Амоксиклав (Антибиотик)", "Рецептурный бланк.\nПациент: Смирнова Елена Викторовна.\nНазначено: Амоксиклав таблетки 875+125 мг по 1 таб дважды в день во время еды.\nДлительность: 7 дней.\nВрач: ЛОР-педиатр Петров К.Р., Лицензия №5412."),
        Pair("Сумамед", "Рецептурный лист №77-А.\nПациент Козлов Д.О. Азитромицин 500мг, форма выпуска Сумамед капсулы.\nСхема приема: по 1 капс в сутки в течение трех дней.\nДоктор: Инфекционист Громова Т.И."),
        Pair("Конкор", "Пациент Васильева Анна Петровна. Рецепт на Бисопролол (Конкор) 5мг по одной таблетке утром натощак при гипертонии. Курс: Длительно до коррекции.\nВрач-кардиолог Морозов С.А."),
        Pair("Зодак Express", "Рецепт №8193. Пациент Павлов А.И., Зодак Express таблетки (Цетиризин) 10мг по 1 таб вечером перед сном при признаках сезонного поллиноза.\nСрок лечения: 10 дней.\nВрач Аллерголог Орлова В.С.")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("prescription_screen")
    ) {
        // App title
        Text(
            text = "ИИ-Поиск по рецептам",
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Сфотографируйте или вставьте рукописный текст рецепта. ИИ-модель Gemini распознает компоненты, выпишет схему лечения и найдет соответствующие препараты.",
            fontSize = 13.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        // API Status indicator
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isConfigured) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
            )
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isConfigured) Icons.Default.CloudQueue else Icons.Default.PortableWifiOff,
                    contentDescription = "Status",
                    tint = if (isConfigured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isConfigured) "Интеграция ИИ Gemini активна" else "Режим ИИдемо-симулятора",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (isConfigured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = if (isConfigured) "Распознавание работает в реальном времени через веб-модель gemini-3.5-flash."
                        else "API-ключ GEMINI_API_KEY не задан. Нажмите на шаблон ниже, чтобы испытать интеллект-экстрактор в действии!",
                        fontSize = 11.sp,
                        color = Color.DarkGray
                    )
                }
            }
        }

        // Templates Row
        Text(text = "Примеры/Шаблоны для теста:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(samplePrescriptions) { (title, contents) ->
                Card(
                    modifier = Modifier
                        .clickable {
                            viewModel.updatePrescriptionText(contents)
                            viewModel.clearAnalysis()
                        },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Input Text Area
        OutlinedTextField(
            value = text,
            onValueChange = {
                viewModel.updatePrescriptionText(it)
                viewModel.clearAnalysis()
            },
            placeholder = { Text("Вставьте текст рецепта или нажмите на пример выше...", fontSize = 13.sp, color = Color.Gray) },
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .testTag("prescription_text_input"),
            shape = RoundedCornerShape(14.dp),
            maxLines = 5,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { viewModel.runPrescriptionAnalysis() },
            enabled = text.isNotBlank() && !isAnalyzing,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("run_ai_scan_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            if (isAnalyzing) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Распознавание...", fontWeight = FontWeight.Bold)
            } else {
                Icon(imageVector = Icons.Default.Bolt, contentDescription = "AI")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Распознать через ИИ", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // AI Results Sheet
        AnimatedVisibility(
            visible = lastResult != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            lastResult?.let { res ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                        .testTag("prescription_results_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TaskAlt,
                                contentDescription = "Done",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Результат расшифровки",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 16.sp
                            )
                        }
                        if (res.isMock) {
                            Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                                Text("ЭМУЛЯТОР ИИ", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                Text("GEMINI LIVE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Detail list rows
                    DetailRow(label = "Пациент:", value = res.patientName)
                    DetailRow(label = "Препарат:", value = res.medication.ifBlank { "Не указано торговое имя" })
                    DetailRow(label = "Действующее вещ-во:", value = res.activeIngredient, valueColor = MaterialTheme.colorScheme.primary, isBold = true)
                    DetailRow(label = "Дозировка:", value = res.dosage)
                    DetailRow(label = "Схема приема:", value = res.frequency)
                    DetailRow(label = "Курс:", value = res.durationText)
                    DetailRow(label = "ФИО Врача:", value = res.doctorName)

                    Divider(modifier = Modifier.padding(vertical = 12.dp))

                    // Searching match in catalog
                    Text(
                        text = "Совпадение в нашей аптеке:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val matchingProduct = products.find {
                        it.activeIngredient.contains(res.activeIngredient, ignoreCase = true) ||
                        it.name.contains(res.activeIngredient, ignoreCase = true) ||
                        (res.medication.isNotBlank() && it.name.contains(res.medication, ignoreCase = true))
                    }

                    if (matchingProduct != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(1.dp, RoundedCornerShape(10.dp)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Match",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(matchingProduct.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("${matchingProduct.price.toInt()} ₽ • На складе ${matchingProduct.stock} шт.", fontSize = 11.sp, color = Color.DarkGray)
                                    }
                                }
                                Button(
                                    onClick = { viewModel.addToCart(matchingProduct) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(30.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Text("Купить", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        // Helpful message
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = "Info", tint = Color.Gray, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "К сожалению, прямого соответствия с ингредиентом '${res.activeIngredient}' не найдено. Обратитесь к фармацевту в чате.",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.clearAnalysis() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Отклонить", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { viewModel.acceptAndSavePrescription() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Сохранить рецепт", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, valueColor: Color = Color.Unspecified, isBold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(text = label, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.width(110.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            color = valueColor,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

// ==========================================
// SHOPPING CART SCREEN
// ==========================================
@Composable
fun CartScreen(viewModel: PharmacyViewModel) {
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartTotal by viewModel.cartTotal.collectAsStateWithLifecycle()
    val defaultAddress by viewModel.userAddress.collectAsStateWithLifecycle()

    var checkoutAddress by remember { mutableStateOf(defaultAddress) }
    var selectedDeliveryType by remember { mutableStateOf("EXPRESS") } // EXPRESS, COURIER, PICKUP
    var checkoutSuccessOrderId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cart_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .padding(16.dp)
        ) {
            Text(
                text = "Моя корзина",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }

        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = "Empty",
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Корзина пуста",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Добавьте лекарства из каталога или воспользуйтесь распознаванием рецептов.",
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = { viewModel.navigateTo("catalog") },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Перейти к покупкам")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Cart Items List
                Card(
                    modifier = Modifier.fillMaxWidth().shadow(1.dp, RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Выбранные товары:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        cartItems.forEach { item ->
                            CartItemRow(item = item,
                                onAdd = { viewModel.updateCartQuantity(item.productId, item.quantity + 1) },
                                onMinus = { viewModel.updateCartQuantity(item.productId, item.quantity - 1) },
                                onDelete = { viewModel.removeFromCart(item.productId) }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Prescription Safety Check Alert
                val containsPrescriptionItem = cartItems.any { it.isPrescriptionRequired }
                if (containsPrescriptionItem) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock", tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    "В корзине есть рецептурный препарат",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    "При доставке курьер попросит вас предъявить бумажный или электронный рецепт (распознанный в кабинете).",
                                    fontSize = 10.sp,
                                    color = Color.DarkGray
                                )
                            }
                        }
                    }
                }

                // Delivery Options Configuration
                Card(
                    modifier = Modifier.fillMaxWidth().shadow(1.dp, RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Выберите вариант доставки:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DeliveryOptionCard(
                                title = "Экспресс",
                                sub = "30-50 мин",
                                selected = selectedDeliveryType == "EXPRESS",
                                modifier = Modifier.weight(1f)
                            ) { selectedDeliveryType = "EXPRESS" }

                            DeliveryOptionCard(
                                title = "Курьер",
                                sub = "К времени",
                                selected = selectedDeliveryType == "COURIER",
                                modifier = Modifier.weight(1f)
                            ) { selectedDeliveryType = "COURIER" }

                            DeliveryOptionCard(
                                title = "Самовывоз",
                                sub = "0 ₽ • 15 мин",
                                selected = selectedDeliveryType == "PICKUP",
                                modifier = Modifier.weight(1f)
                            ) { selectedDeliveryType = "PICKUP" }
                        }

                        if (selectedDeliveryType != "PICKUP") {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Адрес доставки:", fontSize = 12.sp, color = Color.Gray)
                            OutlinedTextField(
                                value = checkoutAddress,
                                onValueChange = { checkoutAddress = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                maxLines = 2,
                                shape = RoundedCornerShape(8.dp),
                                textStyle = TextStyle(fontSize = 13.sp)
                            )
                        } else {
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Store, contentDescription = "Store", tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Аптека на ул. Большая Садовая, д. 10. Забрать можно сегодня.", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Price Summary Sheet
                val shipTotal = if (selectedDeliveryType == "PICKUP") 0.0 else 150.0
                val grandTotal = cartTotal + shipTotal

                Card(
                    modifier = Modifier.fillMaxWidth().shadow(1.dp, RoundedCornerShape(14.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("Сумма по товарам:", fontSize = 12.sp, color = Color.Gray)
                            Text("${cartTotal.toInt()} ₽", fontSize = 12.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceBetween) {
                            Text("Доставка:", fontSize = 12.sp, color = Color.Gray)
                            Text(if (shipTotal == 0.0) "Бесплатно" else "${shipTotal.toInt()} ₽", fontSize = 12.sp)
                        }
                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("Итого к оплате:", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("${grandTotal.toInt()} ₽", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        
                        val pointsCashback = (grandTotal * 0.05).toInt()
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Stars, contentDescription = "Stars", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Вернем бонусными баллами: +$pointsCashback", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        viewModel.checkout(checkoutAddress, selectedDeliveryType)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("checkout_order_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Оформить онлайн-заказ", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
fun CartItemRow(item: CartItemEntity, onAdd: () -> Unit, onMinus: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_row_${item.productId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text("${item.price.toInt()} ₽ / шт", fontSize = 11.sp, color = Color.Gray)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "Minus", modifier = Modifier.size(16.dp))
            }
            Text(item.quantity.toString(), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 8.dp))
            IconButton(onClick = onAdd, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Plus", modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun DeliveryOptionCard(title: String, sub: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .shadow(1.dp, RoundedCornerShape(10.dp)),
        border = BorderStroke(
            1.5.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (selected) MaterialTheme.colorScheme.primary else Color.Black)
            Spacer(modifier = Modifier.height(2.dp))
            Text(sub, fontSize = 10.sp, color = Color.Gray)
        }
    }
}


// ==========================================
// REAL-TIME ORDER TRACKING SCREEN & MAP
// ==========================================
@Composable
fun OrdersScreen(viewModel: PharmacyViewModel) {
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()
    val trackingOrderId by viewModel.activeTrackingOrderId.collectAsStateWithLifecycle()
    val activeTrackedOrder by viewModel.trackedOrder.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("orders_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .padding(16.dp)
        ) {
            Text(
                text = "Отслеживание доставки",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Active Tracking Widget
            activeTrackedOrder?.let { order ->
                item {
                    Text(
                        text = "Активный заказ в пути:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OrderTrackingCard(order = order)
                }
            }

            // Section 2: Order History List
            item {
                Text(
                    text = "История заказов:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (orders.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("У вас пока нет оформленных заказов.", color = Color.Gray, fontSize = 13.sp)
                    }
                }
            } else {
                items(orders) { oldOrder ->
                    val isSelected = trackingOrderId == oldOrder.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(1.dp, RoundedCornerShape(12.dp))
                            .clickable { viewModel.selectOrderForTracking(oldOrder.id) },
                        border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("Код: ${oldOrder.id}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                val statusTextMap = mapOf(
                                    "PENDING" to "Оформлен",
                                    "PACKING" to "Сборка",
                                    "SHIPPED" to "В пути",
                                    "DELIVERED" to "Доставлен"
                                )
                                val statusColorMap = mapOf(
                                    "PENDING" to MaterialTheme.colorScheme.primary,
                                    "PACKING" to Color(0xFFFFB300),
                                    "SHIPPED" to Color(0xFF10B981),
                                    "DELIVERED" to Color.Gray
                                )
                                Badge(containerColor = statusColorMap[oldOrder.status]?.copy(alpha = 0.15f) ?: Color.LightGray) {
                                    Text(
                                        text = statusTextMap[oldOrder.status] ?: oldOrder.status,
                                        color = statusColorMap[oldOrder.status] ?: Color.Black,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(oldOrder.itemsSummary, fontSize = 12.sp, color = Color.DarkGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Divider(modifier = Modifier.padding(vertical = 8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                Text("Доставка: ${oldOrder.deliveryType}", fontSize = 11.sp, color = Color.Gray)
                                Text("Сумма: ${oldOrder.totalPrice.toInt()} ₽", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderTrackingCard(order: OrderEntity) {
    val infiniteTransition = rememberInfiniteTransition(label = "Radar")
    val pulseRatio by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Pulsing"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(24.dp))
            .testTag("order_tracking_widget_${order.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondaryContainer),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Status description
            Row(modifier = Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Заказ №${order.id.take(6).uppercase()}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when (order.status) {
                            "PENDING" -> "Заказ готовится фармацевтами..."
                            "PACKING" -> "Лекарства упакованы в термопакет!"
                            "SHIPPED" -> "Курьер в пути • Экспресс-доставка"
                            "DELIVERED" -> "Курьер прибыл! Будьте здоровы."
                            else -> "Состояние заказа..."
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                
                // Beautiful status time badge mirroring the high-fidelity guidelines
                val minutesLeft = if (order.progress >= 1.0f) "Доставлен" else "${((1.0f - order.progress) * 15 + 3).toInt()} мин"
                Box(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = minutesLeft,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Progress Slider mockup
            LinearProgressIndicator(
                progress = order.progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Grid statuses labels
            Row(modifier = Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                StatusTickLabel(label = "Оформлен", active = order.progress >= 0.15f)
                StatusTickLabel(label = "Сборка", active = order.progress >= 0.40f)
                StatusTickLabel(label = "Доставка", active = order.progress >= 0.70f)
                StatusTickLabel(label = "Вручен", active = order.progress >= 1.0f)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // HIGH FIDELITY MEMORABLE GPS MAP BOARD CANVAS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(2.dp, MaterialTheme.colorScheme.secondaryContainer)
                    .drawBehind {
                        // Drawing modern futuristic clean radar style map grid lines!
                        val gridSpacing = 40.dp.toPx()
                        for (x in 0..(size.width / gridSpacing).toInt()) {
                            drawLine(
                                color = Color.LightGray.copy(alpha = 0.3f),
                                start = Offset(x * gridSpacing, 0f),
                                end = Offset(x * gridSpacing, size.height),
                                strokeWidth = 1f
                            )
                        }
                        for (y in 0..(size.height / gridSpacing).toInt()) {
                            drawLine(
                                color = Color.LightGray.copy(alpha = 0.3f),
                                start = Offset(0f, y * gridSpacing),
                                end = Offset(size.width, y * gridSpacing),
                                strokeWidth = 1f
                            )
                        }

                        // Drawing custom road pathways
                        val roadPathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        val road1Start = Offset(20.dp.toPx(), 40.dp.toPx())
                        val intersection = Offset(140.dp.toPx(), 40.dp.toPx())
                        val road2End = Offset(140.dp.toPx(), 140.dp.toPx())
                        val userHome = Offset(size.width - 30.dp.toPx(), 140.dp.toPx())

                        // Main road from dispatch to user
                        drawLine(
                            color = Color.LightGray,
                            start = road1Start,
                            end = intersection,
                            strokeWidth = 12f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.LightGray,
                            start = intersection,
                            end = road2End,
                            strokeWidth = 12f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.LightGray,
                            start = road1Start,
                            end = road2End, // diagonal bypass
                            strokeWidth = 12f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.LightGray,
                            start = road2End,
                            end = userHome,
                            strokeWidth = 12f,
                            cap = StrokeCap.Round
                        )

                        // Draw dispatch center (Pharmacy store)
                        drawCircle(
                            color = Color(0xFF007A55),
                            radius = 16f,
                            center = road1Start
                        )

                        // Draw User Home (Target)
                        drawCircle(
                            color = Color(0xFFE11D48).copy(alpha = 0.3f * pulseRatio),
                            radius = 28f,
                            center = userHome
                        )
                        drawCircle(
                            color = Color(0xFFE11D48),
                            radius = 14f,
                            center = userHome
                        )

                        // Interpolate Courier Position representing order.progress
                        // progress 0.15 to 0.40 (in pharmacy) -> courier at dispatch
                        // progress 0.40 to 1.0 -> courier flies on road towards userHome
                        val pos: Offset = if (order.progress <= 0.40f) {
                            road1Start
                        } else if (order.progress >= 1.0f) {
                            userHome
                        } else {
                            // Interpolate between road1Start and userHome
                            val step = (order.progress - 0.40f) / 0.60f
                            // Let's make it follow the bypass and last road straight
                            if (step <= 0.5f) {
                                val s = step * 2f
                                Offset(
                                    road1Start.x + (road2End.x - roadStart(road1Start.x)) * s,
                                    road1Start.y + (road2End.y - road1Start.y) * s
                                )
                            } else {
                                val s = (step - 0.5f) * 2f
                                Offset(
                                    road2End.x + (userHome.x - road2End.x) * s,
                                    road2End.y + (userHome.y - road2End.y) * s
                                )
                            }
                        }

                        // Courier Radar pulse ring
                        if (order.status == "SHIPPED") {
                            drawCircle(
                                color = Color(0xFF10B981).copy(alpha = 0.4f * (1f - pulseRatio)),
                                radius = 30f * pulseRatio,
                                center = pos
                            )
                        }

                        // Draw Courier Vehicle Circle
                        drawCircle(
                            color = Color(0xFF10B981),
                            radius = 18f,
                            center = pos
                        )
                    }
            ) {
                // Overlay label values
                Box(modifier = Modifier.padding(10.dp).background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp).align(Alignment.TopStart)) {
                    Text("Dispatch: Аптека Экспресс", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                }
                Box(modifier = Modifier.padding(10.dp).background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp).align(Alignment.BottomEnd)) {
                    Text("Дом (Мария М.)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE11D48))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Support courier description details
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.SupportAgent, contentDescription = "Agent", tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = order.riderName, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(text = "Доставит лекарства вовремя • ${order.riderPhone}", fontSize = 10.sp, color = Color.Gray)
                        }
                    }
                    IconButton(
                        onClick = { /* Simulated dial action */ },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(imageVector = Icons.Default.Phone, contentDescription = "Call", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// Simple internal helper
private fun roadStart(v: Float) = v

@Composable
fun StatusTickLabel(label: String, active: Boolean) {
    Text(
        text = label,
        fontSize = 11.sp,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        color = if (active) MaterialTheme.colorScheme.secondary else Color.Gray.copy(alpha = 0.7f)
    )
}

// ==========================================
// USER PROFILE SCREEN (CABINET)
// ==========================================
@Composable
fun ProfileScreen(viewModel: PharmacyViewModel) {
    val name by viewModel.userName.collectAsStateWithLifecycle()
    val phone by viewModel.userPhone.collectAsStateWithLifecycle()
    val address by viewModel.userAddress.collectAsStateWithLifecycle()
    val logoPoints by viewModel.userPoints.collectAsStateWithLifecycle()
    val savedPrescriptions by viewModel.allPrescriptions.collectAsStateWithLifecycle()

    var editMode by remember { mutableStateOf(false) }
    var inputName by remember { mutableStateOf(name) }
    var inputPhone by remember { mutableStateOf(phone) }
    var inputAddress by remember { mutableStateOf(address) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("profile_screen")
    ) {
        // App title
        Text(
            text = "Личный кабинет",
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Редактируйте параметры доставки, копите баллы лояльности и просматривайте электронные рецепты от врачей.",
            fontSize = 13.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        // VIP Loyalty reward ticket
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(2.dp, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Карта здоровья", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.Default.Stars, contentDescription = "Star", tint = Color(0xFFFFD700), modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "$logoPoints БАЛЛОВ",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Вы экономите 5% с каждого заказа • Покупатель: $name",
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Profile Details block
        Card(
            modifier = Modifier.fillMaxWidth().shadow(1.dp, RoundedCornerShape(14.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    Text("Данные клиента", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    IconButton(onClick = {
                        if (editMode) {
                            viewModel.updateProfile(inputName, inputPhone, inputAddress)
                        } else {
                            inputName = name
                            inputPhone = phone
                            inputAddress = address
                        }
                        editMode = !editMode
                    }, modifier = Modifier.testTag("edit_profile_btn")) {
                        Icon(
                            imageVector = if (editMode) Icons.Default.Save else Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (editMode) {
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("ФИО Клиента") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = inputPhone,
                        onValueChange = { inputPhone = it },
                        label = { Text("Телефон") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    OutlinedTextField(
                        value = inputAddress,
                        onValueChange = { inputAddress = it },
                        label = { Text("Адрес по умолчанию") },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    ProfileFieldRow(label = "ФИО:", value = name)
                    ProfileFieldRow(label = "Телефон:", value = phone)
                    ProfileFieldRow(label = "Адрес доставки:", value = address)
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Electronic Recipe section
        Text("Мои сохраненные ИИ-рецепты:", fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))

        if (savedPrescriptions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(14.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Receipt, contentDescription = "None", tint = Color.LightGray, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Рецептов пока нет", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Gray)
                    Text("Отсканируйте бумажный рецепт на вкладке \"ИИ-Рецепт\".", fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                savedPrescriptions.forEach { prsc ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(1.dp, RoundedCornerShape(12.dp))
                            .testTag("recipe_item_${prsc.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Verified, contentDescription = "Ver", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(prsc.medication, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                IconButton(onClick = { viewModel.deletePrescription(prsc.id) }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Del", tint = Color.Gray, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            DetailRow(label = "Действующее вещ-во:", value = prsc.activeIngredient, valueColor = MaterialTheme.colorScheme.primary, isBold = true)
                            DetailRow(label = "Дозировка и курс:", value = "${prsc.dosage} • ${prsc.durationText}")
                            DetailRow(label = "Схема приема:", value = prsc.frequency)
                            DetailRow(label = "Пациент:", value = prsc.patientName)
                            DetailRow(label = "Выписал врач:", value = prsc.doctorName)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileFieldRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(text = label, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = Color.Gray, modifier = Modifier.width(90.dp))
        Text(text = value, fontSize = 12.sp, color = Color.Black, modifier = Modifier.weight(1f))
    }
}


// ==========================================
// PRODUCT DETAIL INFOS DIALOG OVERLAY
// ==========================================
@Composable
fun ProductDetailsDialog(product: ProductEntity, onDismiss: () -> Unit, onAdd: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .shadow(8.dp, RoundedCornerShape(20.dp))
                .testTag("product_detail_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    Text(
                        text = product.category,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Действующее вещество: ${product.activeIngredient}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                )

                // Subtitle details line
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    if (product.isPrescriptionRequired) {
                        Badge(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)) {
                            Text("ПО РЕЦЕПТУ", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.padding(4.dp))
                        }
                    } else {
                        Badge(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                            Text("БЕЗ РЕЦЕПТА", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.padding(4.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("В наличии: ${product.stock} шт.", fontSize = 12.sp, color = Color.Gray)
                }

                Text(
                    text = "Описание и назначение препарата:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = product.description,
                    fontSize = 12.sp,
                    color = Color.DarkGray,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                    lineHeight = 16.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = "Shield",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Перед применением препарата обязательно проконсультируйтесь с лечащим врачом и ознакомьтесь с инструкцией.",
                        fontSize = 10.sp,
                        color = Color.DarkGray,
                        lineHeight = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    Arrangement.SpaceBetween,
                    Alignment.CenterVertically
                ) {
                    Column {
                        Text("Цена в аптеке:", fontSize = 10.sp, color = Color.Gray)
                        Text("${product.price.toInt()} ₽", fontWeight = FontWeight.Black, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Button(
                        onClick = onAdd,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_from_details_btn")
                    ) {
                        Text("Добавить в корзину", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
