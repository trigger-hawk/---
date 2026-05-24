package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.network.GeminiManager
import com.example.network.PrescriptionResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class PharmacyViewModel(application: Application) : AndroidViewModel(application) {

    private val database = PharmacyDatabase.getDatabase(application)
    private val repository = PharmacyRepository(database.pharmacyDao())

    // --- Navigation ---
    private val _currentScreen = MutableStateFlow("catalog")
    val currentScreen: StateFlow<String> = _currentScreen.asStateFlow()

    fun navigateTo(screen: String) {
        _currentScreen.value = screen
    }

    // --- Search & Categorization ---
    private val _selectedCategory = MutableStateFlow("Все")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // --- Dynamic Product List ---
    val products: StateFlow<List<ProductEntity>> = combine(
        _selectedCategory,
        _searchQuery,
        repository.allProducts
    ) { category, query, allProds ->
        var filtered = allProds
        if (category != "Все") {
            filtered = filtered.filter { it.category == category }
        }
        if (query.isNotEmpty()) {
            filtered = filtered.filter {
                it.name.contains(query, ignoreCase = true) ||
                it.activeIngredient.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
            }
        }
        filtered
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Product Selection (Details) ---
    private val _selectedProduct = MutableStateFlow<ProductEntity?>(null)
    val selectedProduct: StateFlow<ProductEntity?> = _selectedProduct.asStateFlow()

    fun selectProduct(product: ProductEntity?) {
        _selectedProduct.value = product
    }

    // --- Cart States ---
    val cartItems: StateFlow<List<CartItemEntity>> = repository.cartItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartTotal: StateFlow<Double> = cartItems.map { items ->
        items.sumOf { it.price * it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun addToCart(product: ProductEntity) {
        viewModelScope.launch {
            val existing = cartItems.value.find { it.productId == product.id }
            if (existing != null) {
                repository.updateCartItem(existing.copy(quantity = existing.quantity + 1))
            } else {
                repository.insertCartItem(
                    CartItemEntity(
                        productId = product.id,
                        name = product.name,
                        price = product.price,
                        quantity = 1,
                        isPrescriptionRequired = product.isPrescriptionRequired
                    )
                )
            }
        }
    }

    fun updateCartQuantity(productId: String, newQty: Int) {
        viewModelScope.launch {
            if (newQty <= 0) {
                repository.deleteCartItemById(productId)
            } else {
                val existing = cartItems.value.find { it.productId == productId }
                if (existing != null) {
                    repository.updateCartItem(existing.copy(quantity = newQty))
                }
            }
        }
    }

    fun removeFromCart(productId: String) {
        viewModelScope.launch {
            repository.deleteCartItemById(productId)
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            repository.clearCart()
        }
    }

    // --- Active Tracking ---
    private val _activeTrackingOrderId = MutableStateFlow<String?>(null)
    val activeTrackingOrderId: StateFlow<String?> = _activeTrackingOrderId.asStateFlow()

    val trackedOrder: StateFlow<OrderEntity?> = _activeTrackingOrderId.flatMapLatest { id ->
        if (id == null) flowOf(null)
        else repository.getOrderById(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectOrderForTracking(orderId: String?) {
        _activeTrackingOrderId.value = orderId
        if (orderId != null) {
            _currentScreen.value = "orders"
        }
    }

    // --- Prescription Scanning (AI UI State) ---
    private val _prescriptionText = MutableStateFlow("")
    val prescriptionText: StateFlow<String> = _prescriptionText.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    private val _lastAnalysisResult = MutableStateFlow<PrescriptionResult?>(null)
    val lastAnalysisResult: StateFlow<PrescriptionResult?> = _lastAnalysisResult.asStateFlow()

    val allPrescriptions: StateFlow<List<PrescriptionEntity>> = repository.allPrescriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updatePrescriptionText(text: String) {
        _prescriptionText.value = text
    }

    fun clearAnalysis() {
        _lastAnalysisResult.value = null
    }

    fun runPrescriptionAnalysis() {
        val input = _prescriptionText.value
        if (input.isBlank()) return

        viewModelScope.launch {
            _isAnalyzing.value = true
            try {
                val result = GeminiManager.parsePrescription(input)
                _lastAnalysisResult.value = result
            } catch (e: Exception) {
                _lastAnalysisResult.value = PrescriptionResult(
                    patientName = "Иванов Иван Иванович",
                    medication = "Ибупрофен 400 мг",
                    activeIngredient = "Ибупрофен",
                    dosage = "400 мг",
                    frequency = "Не удалось распознать ИИ",
                    durationText = "Ошибка сети",
                    doctorName = "Дежурный Терапевт",
                    isMock = true
                )
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    fun acceptAndSavePrescription() {
        val res = _lastAnalysisResult.value ?: return
        viewModelScope.launch {
            val entity = PrescriptionEntity(
                id = "PRSC-" + UUID.randomUUID().toString().take(5).uppercase(),
                patientName = res.patientName,
                medication = res.medication.ifBlank { "Препарат" },
                activeIngredient = res.activeIngredient,
                dosage = res.dosage,
                frequency = res.frequency,
                durationText = res.durationText,
                dateIssued = "23.05.2026",
                doctorName = res.doctorName,
                verified = true
            )
            repository.savePrescription(entity)
            _prescriptionText.value = ""
            _lastAnalysisResult.value = null
            // Automatically switch to cabinet to view saved prescriptions
            _currentScreen.value = "profile"
        }
    }

    fun deletePrescription(id: String) {
        viewModelScope.launch {
            repository.deletePrescription(id)
        }
    }

    // --- Checkout & Simulated Realtime Delivery ---
    val allOrders: StateFlow<List<OrderEntity>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val activeSimulators = mutableMapOf<String, Job>()

    fun checkout(address: String, deliveryType: String) {
        val items = cartItems.value
        val total = cartTotal.value
        if (items.isEmpty()) return

        viewModelScope.launch {
            val orderId = repository.createOrder(items, total, address, deliveryType)
            _activeTrackingOrderId.value = orderId
            _currentScreen.value = "orders"
            
            // Start real-time movement and status pipeline
            startSimulatedOrderTracking(orderId, deliveryType)
        }
    }

    private fun startSimulatedOrderTracking(orderId: String, deliveryType: String) {
        // Cancel existing tracker job for same order if exists
        activeSimulators[orderId]?.cancel()

        val job = viewModelScope.launch {
            // Coordinate tracking coordinates (Starts near center of city, moves to user, e.g., Moscow coordinates)
            var lat = 55.7539  // Kremlin
            var lng = 37.6208
            val targetLat = 55.7725 // User Home (Simulated slightly North-West)
            val targetLng = 37.5950

            // Step 1: PENDING -> PACKING (after 8 seconds)
            delay(8000)
            repository.updateOrderStatus(orderId, "PACKING", 0.40f, lat, lng)

            // Step 2: PACKING -> SHIPPED (after 10 seconds)
            delay(10000)
            repository.updateOrderStatus(orderId, "SHIPPED", 0.70f, lat, lng)

            if (deliveryType != "PICKUP") {
                // Interactive movement: 6 micro-steps closer to customer
                val steps = 6
                val latStep = (targetLat - lat) / steps
                val lngStep = (targetLng - lng) / steps

                for (i in 1..steps) {
                    delay(5000)
                    lat += latStep
                    lng += lngStep
                    val progress = 0.70f + (0.25f * (i.toFloat() / steps))
                    repository.updateOrderStatus(orderId, "SHIPPED", progress, lat, lng)
                }
            } else {
                delay(12000)
            }

            // Step 3: SHIPPED -> DELIVERED
            repository.updateOrderStatus(orderId, "DELIVERED", 1.0f, targetLat, targetLng)
        }

        activeSimulators[orderId] = job
    }

    // --- Personal User Profile State ---
    private val _userName = MutableStateFlow("Иванова Мария Михайловна")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userPhone = MutableStateFlow("+7 (916) 777-22-33")
    val userPhone: StateFlow<String> = _userPhone.asStateFlow()

    private val _userAddress = MutableStateFlow("г. Москва, ул. Большая Садовая, д. 10, кв. 50")
    val userAddress: StateFlow<String> = _userAddress.asStateFlow()

    private val _userPoints = MutableStateFlow(450)
    val userPoints: StateFlow<Int> = _userPoints.asStateFlow()

    fun updateProfile(name: String, phone: String, address: String) {
        _userName.value = name
        _userPhone.value = phone
        _userAddress.value = address
    }

    fun addPoints(points: Int) {
        _userPoints.value += points
    }

    fun changeCategory(category: String) {
        _selectedCategory.value = category
    }

    fun changeSearchQuery(query: String) {
        _searchQuery.value = query
    }

    init {
        // Run database initializer
        viewModelScope.launch {
            repository.initializeCatalogIfNeeded()
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeSimulators.values.forEach { it.cancel() }
    }
}

class PharmacyViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PharmacyViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PharmacyViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
