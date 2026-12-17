package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ServiceType
import com.example.data.model.TechAvailability
import com.example.data.model.TechSpecialty
import com.example.data.model.Technician
import com.example.data.model.UserProfile
import com.example.data.model.WorkspaceRole
import com.example.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val ADMIN_EMAIL = "aayan54570@gmail.com"

class HomecareRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = com.google.firebase.Firebase.auth,
) {
  constructor(
    context: Context
  ) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  fun isAdminEmail(email: String?): Boolean =
    email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          logAndRethrowStreamError(error, OperationType.GET, path, uid)
        }
    )
  }

  suspend fun ensureUserProfile(
    uid: String,
    displayName: String,
    email: String,
    initialLanguage: AppLanguage,
  ): Result<Unit> {
    val docPath = "users/$uid"
    return try {
      val activeUid = requireUserId()
      check(activeUid == uid) { "Signed-in user mismatch" }
      val docRef = db.collection("users").document(uid)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val safeName = displayName.trim().ifBlank { "AM Customer" }.take(80)
        val payload =
          buildMap<String, Any> {
            put("userId", uid)
            put("displayName", safeName)
            if (email.isNotBlank()) put("email", email.trim().take(120))
            put("preferredLanguage", initialLanguage.code)
            put("activeWorkspace", WorkspaceRole.CUSTOMER.name)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
          }
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateLanguagePreference(uid: String, language: AppLanguage): Result<Unit> {
    val docPath = "users/$uid"
    return try {
      val activeUid = requireUserId()
      check(activeUid == uid) { "Signed-in user mismatch" }
      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "preferredLanguage" to language.code,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateActiveWorkspace(uid: String, role: WorkspaceRole): Result<Unit> {
    val docPath = "users/$uid"
    return try {
      val activeUid = requireUserId()
      check(activeUid == uid) { "Signed-in user mismatch" }
      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "activeWorkspace" to role.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  fun observeCustomerBookings(uid: String): Flow<List<Booking>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "bookings"
    emitAll(
      db.collection("bookings")
        .whereEqualTo("customerId", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logAndRethrowStreamError(error, OperationType.LIST, path, uid)
        }
    )
  }

  fun observeTechnicianBookings(uid: String): Flow<List<Booking>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "bookings"
    emitAll(
      db.collection("bookings")
        .whereEqualTo("technicianUid", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logAndRethrowStreamError(error, OperationType.LIST, path, uid)
        }
    )
  }

  fun observeAllBookingsForAdmin(uid: String): Flow<List<Booking>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "bookings"
    emitAll(
      db.collection("bookings")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          logAndRethrowStreamError(error, OperationType.LIST, path, uid)
        }
    )
  }

  fun observeOwnTechnicianProfile(uid: String): Flow<Technician?> = flow {
    if (uid.isBlank()) {
      emit(null)
      return@flow
    }
    val path = "technicians"
    emitAll(
      db.collection("technicians")
        .whereEqualTo("ownerUid", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Technician::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .firstOrNull()
        }
        .catch { error ->
          logAndRethrowStreamError(error, OperationType.LIST, path, uid)
        }
    )
  }

  fun observeAllTechniciansForAdmin(uid: String): Flow<List<Technician>> = flow {
    if (uid.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "technicians"
    emitAll(
      db.collection("technicians")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Technician::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name.lowercase() }
        }
        .catch { error ->
          logAndRethrowStreamError(error, OperationType.LIST, path, uid)
        }
    )
  }

  suspend fun createBooking(
    customerName: String,
    customerPhone: String,
    address: String,
    serviceType: ServiceType,
    issueNotes: String,
    scheduledDate: String,
    scheduledSlot: String,
    paymentMethod: PaymentMethod,
    estimatedPriceInr: Int = serviceType.defaultPriceInr,
  ): Result<Unit> {
    var docPath = "bookings"
    return try {
      val uid = requireUserId()
      val cleanName = customerName.trim()
      val cleanPhone = customerPhone.trim()
      val cleanAddress = address.trim()
      require(cleanName.length in 2..80) { "Customer name must be 2 to 80 characters" }
      require(cleanPhone.length in 5..20) { "Phone must be 5 to 20 characters" }
      require(cleanAddress.length in 5..240) { "Address must be 5 to 240 characters" }
      val finalPrice = estimatedPriceInr.coerceIn(serviceType.defaultPriceInr, 100000)

      val docRef = db.collection("bookings").document()
      docPath = docRef.path
      val initialPaymentStatus =
        if (paymentMethod == PaymentMethod.CASH_ON_SERVICE) {
          PaymentStatus.PENDING.name
        } else {
          PaymentStatus.PAID.name
        }

      val payload =
        mapOf(
          "customerId" to uid,
          "customerName" to cleanName,
          "customerPhone" to cleanPhone,
          "address" to cleanAddress,
          "serviceType" to serviceType.name,
          "issueNotes" to issueNotes.trim().take(500),
          "scheduledDate" to scheduledDate.trim().take(40),
          "scheduledSlot" to scheduledSlot.trim().take(40),
          "estimatedPriceInr" to finalPrice,
          "paymentMethod" to paymentMethod.name,
          "paymentStatus" to initialPaymentStatus,
          "status" to BookingStatus.REQUESTED.name,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun payForBooking(bookingId: String, paymentMethod: PaymentMethod): Result<Unit> {
    val docPath = "bookings/$bookingId"
    return try {
      requireUserId()
      require(bookingId.isNotBlank()) { "Booking ID must not be blank" }
      db.collection("bookings")
        .document(bookingId)
        .update(
          mapOf(
            "paymentMethod" to paymentMethod.name,
            "paymentStatus" to PaymentStatus.PAID.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun cancelBooking(bookingId: String): Result<Unit> {
    val docPath = "bookings/$bookingId"
    return try {
      requireUserId()
      require(bookingId.isNotBlank()) { "Booking ID must not be blank" }
      db.collection("bookings")
        .document(bookingId)
        .update(
          mapOf(
            "status" to BookingStatus.CANCELLED.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun upsertOwnTechnicianProfile(
    existingTechId: String?,
    name: String,
    phone: String,
    specialty: TechSpecialty,
    availability: TechAvailability,
  ): Result<Unit> {
    var docPath = "technicians"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim()
      val cleanPhone = phone.trim()
      require(cleanName.length in 2..80) { "Name must be 2 to 80 characters" }
      require(cleanPhone.length in 5..20) { "Phone must be 5 to 20 characters" }

      if (existingTechId.isNullOrBlank()) {
        val docRef = db.collection("technicians").document()
        docPath = docRef.path
        docRef
          .set(
            mapOf(
              "ownerUid" to uid,
              "name" to cleanName,
              "phone" to cleanPhone,
              "specialty" to specialty.name,
              "availability" to availability.name,
              "rating" to 4.9,
              "completedJobs" to 0L,
              "active" to true,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docPath = "technicians/$existingTechId"
        db.collection("technicians")
          .document(existingTechId)
          .update(
            mapOf(
              "name" to cleanName,
              "phone" to cleanPhone,
              "specialty" to specialty.name,
              "availability" to availability.name,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateOwnTechnicianAvailability(
    techId: String,
    availability: TechAvailability,
  ): Result<Unit> {
    val docPath = "technicians/$techId"
    return try {
      requireUserId()
      require(techId.isNotBlank())
      db.collection("technicians")
        .document(techId)
        .update(
          mapOf(
            "availability" to availability.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateBookingByTechnician(
    bookingId: String,
    nextStatus: BookingStatus,
    notes: String?,
    markPaid: Boolean,
  ): Result<Unit> {
    val docPath = "bookings/$bookingId"
    return try {
      requireUserId()
      require(bookingId.isNotBlank())
      val updates =
        buildMap<String, Any> {
            put("status", nextStatus.name)
            if (notes != null) put("technicianNotes", notes.trim().take(500))
            if (markPaid) put("paymentStatus", PaymentStatus.PAID.name)
            put("updatedAt", FieldValue.serverTimestamp())
          }
          .filterValues { it != null }
      db.collection("bookings").document(bookingId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun adminCreateTechnician(
    ownerUid: String,
    name: String,
    phone: String,
    specialty: TechSpecialty,
  ): Result<Unit> {
    var docPath = "technicians"
    return try {
      val currentUid = requireUserId()
      val cleanName = name.trim()
      val cleanPhone = phone.trim()
      require(cleanName.length in 2..80) { "Name must be 2 to 80 characters" }
      require(cleanPhone.length in 5..20) { "Phone must be 5 to 20 characters" }

      val resolvedOwnerUid = ownerUid.trim().ifBlank { currentUid }.take(128)
      val docRef = db.collection("technicians").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "ownerUid" to resolvedOwnerUid,
            "name" to cleanName,
            "phone" to cleanPhone,
            "specialty" to specialty.name,
            "availability" to TechAvailability.AVAILABLE.name,
            "rating" to 4.9,
            "completedJobs" to 0L,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateTechnician(
    techId: String,
    availability: TechAvailability,
    active: Boolean,
  ): Result<Unit> {
    val docPath = "technicians/$techId"
    return try {
      requireUserId()
      require(techId.isNotBlank())
      db.collection("technicians")
        .document(techId)
        .update(
          mapOf(
            "availability" to availability.name,
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun adminAssignTechnician(bookingId: String, technician: Technician): Result<Unit> {
    val docPath = "bookings/$bookingId"
    return try {
      requireUserId()
      require(bookingId.isNotBlank() && technician.id.isNotBlank())
      db.collection("bookings")
        .document(bookingId)
        .update(
          mapOf(
            "technicianId" to technician.id,
            "technicianUid" to technician.ownerUid,
            "technicianName" to technician.name,
            "status" to BookingStatus.ASSIGNED.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateBookingStatus(
    bookingId: String,
    status: BookingStatus,
    paymentStatus: PaymentStatus,
  ): Result<Unit> {
    val docPath = "bookings/$bookingId"
    return try {
      requireUserId()
      require(bookingId.isNotBlank())
      db.collection("bookings")
        .document(bookingId)
        .update(
          mapOf(
            "status" to status.name,
            "paymentStatus" to paymentStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  private fun logAndRethrowStreamError(
    error: Throwable,
    operationType: OperationType,
    path: String,
    uid: String,
  ) {
    val firestoreError =
      generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(exceptionToLog, operationType, path)
    }
    throw error
  }
}
