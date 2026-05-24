package com.example.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class PharmacyRepository(private val dao: PharmacyDao) {

    val allProducts: Flow<List<ProductEntity>> = dao.getAllProducts()
    val cartItems: Flow<List<CartItemEntity>> = dao.getCartItems()
    val allOrders: Flow<List<OrderEntity>> = dao.getAllOrders()
    val allPrescriptions: Flow<List<PrescriptionEntity>> = dao.getAllPrescriptions()

    fun getProductsByCategory(category: String): Flow<List<ProductEntity>> {
        return if (category == "Все") {
            dao.getAllProducts()
        } else {
            dao.getProductsByCategory(category)
        }
    }

    fun searchProducts(query: String): Flow<List<ProductEntity>> {
        return dao.searchProducts(query)
    }

    fun getOrderById(orderId: String): Flow<OrderEntity?> {
        return dao.getOrderByIdFlow(orderId)
    }

    suspend fun insertCartItem(cartItem: CartItemEntity) {
        dao.insertCartItem(cartItem)
    }

    suspend fun updateCartItem(cartItem: CartItemEntity) {
        dao.updateCartItem(cartItem)
    }

    suspend fun deleteCartItem(cartItem: CartItemEntity) {
        dao.deleteCartItem(cartItem)
    }

    suspend fun deleteCartItemById(productId: String) {
        dao.deleteCartItemById(productId)
    }

    suspend fun clearCart() {
        dao.clearCart()
    }

    suspend fun createOrder(
        items: List<CartItemEntity>,
        totalPrice: Double,
        address: String,
        deliveryType: String
    ): String {
        val orderId = "ORD-" + UUID.randomUUID().toString().take(6).uppercase()
        val itemsSummary = items.joinToString(", ") { "${it.name} x${it.quantity}" }
        
        // Simulating JSON array
        val itemsJsonBuilder = StringBuilder("[")
        items.forEachIndexed { idx, it ->
            itemsJsonBuilder.append("{")
            itemsJsonBuilder.append("\"productId\":\"${it.productId}\",")
            itemsJsonBuilder.append("\"name\":\"${it.name}\",")
            itemsJsonBuilder.append("\"price\":${it.price},")
            itemsJsonBuilder.append("\"quantity\":${it.quantity}")
            itemsJsonBuilder.append("}")
            if (idx < items.size - 1) itemsJsonBuilder.append(",")
        }
        itemsJsonBuilder.append("]")

        val order = OrderEntity(
            id = orderId,
            timestamp = System.currentTimeMillis(),
            itemsSummary = itemsSummary,
            itemsJson = itemsJsonBuilder.toString(),
            totalPrice = totalPrice,
            address = address,
            deliveryType = deliveryType,
            status = "PENDING",
            progress = 0.15f
        )
        dao.insertOrder(order)
        dao.clearCart()
        return orderId
    }

    suspend fun updateOrderStatus(orderId: String, status: String, progress: Float, lat: Double, lng: Double) {
        dao.updateOrderStatus(orderId, status, progress, lat, lng)
    }

    suspend fun savePrescription(prescription: PrescriptionEntity) {
        dao.insertPrescription(prescription)
    }

    suspend fun deletePrescription(id: String) {
        dao.deletePrescription(id)
    }

    suspend fun initializeCatalogIfNeeded() {
        val count = dao.getProductCount()
        if (count == 0) {
            val initialList = listOf(
                // Painkillers (Обезболивающие)
                ProductEntity(
                    id = "p1",
                    name = "Ибупрофен 400 мг",
                    activeIngredient = "Ибупрофен",
                    description = "Эффективный препарат против головной, зубной боли и мигреней. Облегчает воспалительные процессы.",
                    price = 120.0,
                    category = "Обезболивающие",
                    isPrescriptionRequired = false,
                    stock = 45,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p2",
                    name = "Парацетамол Экстра",
                    activeIngredient = "Парацетамол",
                    description = "Жаропонижающее и анальгетическое средство. Подходит при простудных симптомах и общей слабости.",
                    price = 95.0,
                    category = "Обезболивающие",
                    isPrescriptionRequired = false,
                    stock = 80,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p3",
                    name = "Найз Таблетки 100 мг",
                    activeIngredient = "Нимесулид",
                    description = "Нестероидный противовоспалительный препарат широкого спектра действия. Отличный противоболевой эффект.",
                    price = 340.0,
                    category = "Обезболивающие",
                    isPrescriptionRequired = false,
                    stock = 30,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p4",
                    name = "Кетанов Органика 10 мг",
                    activeIngredient = "Кеторолак",
                    description = "ОЧЕНЬ сильный анальгетик для купирования острых болей различного генеза. Применяется по назначению врача.",
                    price = 250.0,
                    category = "Обезболивающие",
                    isPrescriptionRequired = true,
                    stock = 24,
                    imageUrl = ""
                ),

                // Cold & Flu (Простуда и грипп)
                ProductEntity(
                    id = "p5",
                    name = "Терафлю Лимон порошок",
                    activeIngredient = "Парацетамол, Фенилэфрин, Фенирамин",
                    description = "Быстрорастворимый горячий напиток от жара, головной боли, заложенности носа и чихания.",
                    price = 480.0,
                    category = "Простуда и грипп",
                    isPrescriptionRequired = false,
                    stock = 50,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p6",
                    name = "Амиксин капсулы 125 мг",
                    activeIngredient = "Тилорон",
                    description = "Противовирусное средство и индуктор интерферона. Эффективная профилактика гриппа и ОРВИ.",
                    price = 620.0,
                    category = "Простуда и грипп",
                    isPrescriptionRequired = false,
                    stock = 15,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p7",
                    name = "Гексорал спрей аэрозоль",
                    activeIngredient = "Гексэтидин",
                    description = "Антисептический спрей для горла со вкусом мяты. Облегчает першение, борется с грибками и бактериями.",
                    price = 390.0,
                    category = "Простуда и грипп",
                    isPrescriptionRequired = false,
                    stock = 28,
                    imageUrl = ""
                ),

                // Antibiotics (Антибиотики - РЕЦЕПТУРНЫЕ)
                ProductEntity(
                    id = "p8",
                    name = "Амоксиклав таблетки 875+125 мг",
                    activeIngredient = "Амоксициллин, Клавулановая кислота",
                    description = "Антибиотик пенициллинового ряда широкого действия для ЛОР-органов, дыхательных и мочеполовых путей.",
                    price = 410.0,
                    category = "Антибиотики",
                    isPrescriptionRequired = true,
                    stock = 12,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p9",
                    name = "Сумамед капсулы 500 мг",
                    activeIngredient = "Азитромицин",
                    description = "Сильный макролидный антибиотик трехдневного курса применения. Уничтожает бактериальные инфекции.",
                    price = 580.0,
                    category = "Антибиотики",
                    isPrescriptionRequired = true,
                    stock = 8,
                    imageUrl = ""
                ),

                // Allergy (Аллергия)
                ProductEntity(
                    id = "p10",
                    name = "Супрастин таблетки 25 мг",
                    activeIngredient = "Хлоропирамин",
                    description = "Проверенное временем антигистаминное средство первого поколения. Снимает отек и сильный зуд.",
                    price = 190.0,
                    category = "Аллергия",
                    isPrescriptionRequired = false,
                    stock = 60,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p11",
                    name = "Зодак Express 10 мг",
                    activeIngredient = "Цетиризин",
                    description = "Антигистаминное средство 2-го поколения. Не вызывает сонливости, действует в течение 24 часов.",
                    price = 320.0,
                    category = "Аллергия",
                    isPrescriptionRequired = false,
                    stock = 35,
                    imageUrl = ""
                ),

                // Vitamins & Supplements (Витамины и БАД)
                ProductEntity(
                    id = "p12",
                    name = "Магне В6 Форте таблетки",
                    activeIngredient = "Магний, Пиридоксин",
                    description = "Восполняет дефицит магния, улучшает работу нервной системы, успокаивает сон и снимает мышечные спазмы.",
                    price = 790.0,
                    category = "Витамины и БАД",
                    isPrescriptionRequired = false,
                    stock = 40,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p13",
                    name = "Д3-Капс капсулы 5000 МЕ",
                    activeIngredient = "Колекальциферол (Витамин D3)",
                    description = "Органический витамин D3 высокой концентрации. Поддерживает иммунитет, зубы, кости и общий тонус организма.",
                    price = 680.0,
                    category = "Витамины и БАД",
                    isPrescriptionRequired = false,
                    stock = 50,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p14",
                    name = "Алфавит Классик витаминный комплекс",
                    activeIngredient = "Поливитамины и минералы",
                    description = "Сбалансировано разделенные по трем приемам таблетки для идеального усвоения микроэлементов.",
                    price = 450.0,
                    category = "Витамины и БАД",
                    isPrescriptionRequired = false,
                    stock = 30,
                    imageUrl = ""
                ),

                // Cardiovascular (Сердечно-сосудистые)
                ProductEntity(
                    id = "p15",
                    name = "Конкор Таблетки 5 мг",
                    activeIngredient = "Бисопролол",
                    description = "Бета-адреноблокатор для лечения артериальной гипертензии, стенокардии и хронической сердечной недостаточности.",
                    price = 360.0,
                    category = "Сердечные",
                    isPrescriptionRequired = true,
                    stock = 25,
                    imageUrl = ""
                ),
                ProductEntity(
                    id = "p16",
                    name = "Валидол капсулы 60 мг",
                    activeIngredient = "Левоментола раствор в ментил изовалерате",
                    description = "Умеренное сосудорасширяющее седативное средство под язык. Успокаивает сердце при легком стрессе.",
                    price = 85.0,
                    category = "Сердечные",
                    isPrescriptionRequired = false,
                    stock = 100,
                    imageUrl = ""
                )
            )
            dao.insertProducts(initialList)
        }
    }
}
