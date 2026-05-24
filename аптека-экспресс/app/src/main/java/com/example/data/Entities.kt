package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val activeIngredient: String,
    val description: String,
    val price: Double,
    val category: String,
    val isPrescriptionRequired: Boolean,
    val stock: Int,
    val imageUrl: String = ""
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: String,
    val name: String,
    val price: Double,
    val quantity: Int,
    val isPrescriptionRequired: Boolean
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val itemsSummary: String,
    val itemsJson: String,
    val totalPrice: Double,
    val address: String,
    val deliveryType: String, // "EXPRESS", "COURIER", "PICKUP"
    val status: String, // "PENDING" (Подтвержден), "PACKING" (Собирается), "SHIPPED" (В пути), "DELIVERED" (Доставлен)
    val progress: Float, // 0.1f, 0.4f, 0.8f, 1.0f
    val trackingLatitude: Double = 55.7558,
    val trackingLongitude: Double = 37.6173,
    val riderName: String = "Александр",
    val riderPhone: String = "+7 (999) 456-78-90"
)

@Entity(tableName = "prescriptions")
data class PrescriptionEntity(
    @PrimaryKey val id: String,
    val patientName: String,
    val medication: String,
    val activeIngredient: String,
    val dosage: String,
    val frequency: String,
    val durationText: String,
    val dateIssued: String,
    val doctorName: String,
    val verified: Boolean = true
)
