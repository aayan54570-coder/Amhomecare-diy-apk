package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WorkspaceRole {
  CUSTOMER,
  TECHNICIAN,
  ADMIN;

  companion object {
    fun safeFrom(raw: String?): WorkspaceRole =
      entries.firstOrNull { it.name == raw } ?: CUSTOMER
  }
}

enum class ServiceType(val defaultPriceInr: Int, val durationMins: Int) {
  AC_REPAIR(599, 60),
  AC_INSTALLATION(1499, 120),
  FRIDGE_REPAIR(499, 60),
  WASHING_MACHINE_REPAIR(549, 75);

  companion object {
    fun safeFrom(raw: String?): ServiceType =
      entries.firstOrNull { it.name == raw } ?: AC_REPAIR
  }
}

enum class PaymentMethod {
  UPI,
  CARD,
  NET_BANKING,
  CASH_ON_SERVICE;

  companion object {
    fun safeFrom(raw: String?): PaymentMethod =
      entries.firstOrNull { it.name == raw } ?: UPI
  }
}

enum class PaymentStatus {
  PENDING,
  PAID;

  companion object {
    fun safeFrom(raw: String?): PaymentStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

enum class BookingStatus {
  REQUESTED,
  ASSIGNED,
  EN_ROUTE,
  IN_PROGRESS,
  COMPLETED,
  CANCELLED;

  companion object {
    fun safeFrom(raw: String?): BookingStatus =
      entries.firstOrNull { it.name == raw } ?: REQUESTED
  }
}

enum class TechAvailability {
  AVAILABLE,
  BUSY,
  OFFLINE;

  companion object {
    fun safeFrom(raw: String?): TechAvailability =
      entries.firstOrNull { it.name == raw } ?: AVAILABLE
  }
}

enum class TechSpecialty {
  AC_REPAIR,
  AC_INSTALLATION,
  FRIDGE_REPAIR,
  WASHING_MACHINE_REPAIR,
  ALL;

  companion object {
    fun safeFrom(raw: String?): TechSpecialty =
      entries.firstOrNull { it.name == raw } ?: ALL
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val preferredLanguage: String = "EN",
  val activeWorkspace: String = "CUSTOMER",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Technician(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val name: String = "",
  val phone: String = "",
  val specialty: String = TechSpecialty.ALL.name,
  val availability: String = TechAvailability.AVAILABLE.name,
  val rating: Double = 4.9,
  val completedJobs: Long = 0L,
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun specialtyEnum(): TechSpecialty = TechSpecialty.safeFrom(specialty)
  fun availabilityEnum(): TechAvailability = TechAvailability.safeFrom(availability)
}

@Keep
@IgnoreExtraProperties
data class Booking(
  @DocumentId val id: String = "",
  val customerId: String = "",
  val customerName: String = "",
  val customerPhone: String = "",
  val address: String = "",
  val serviceType: String = ServiceType.AC_REPAIR.name,
  val issueNotes: String = "",
  val scheduledDate: String = "",
  val scheduledSlot: String = "",
  val estimatedPriceInr: Long = 599L,
  val paymentMethod: String = PaymentMethod.UPI.name,
  val paymentStatus: String = PaymentStatus.PENDING.name,
  val status: String = BookingStatus.REQUESTED.name,
  val technicianId: String? = null,
  val technicianUid: String? = null,
  val technicianName: String? = null,
  val technicianNotes: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun serviceEnum(): ServiceType = ServiceType.safeFrom(serviceType)
  fun paymentMethodEnum(): PaymentMethod = PaymentMethod.safeFrom(paymentMethod)
  fun paymentStatusEnum(): PaymentStatus = PaymentStatus.safeFrom(paymentStatus)
  fun statusEnum(): BookingStatus = BookingStatus.safeFrom(status)
}
