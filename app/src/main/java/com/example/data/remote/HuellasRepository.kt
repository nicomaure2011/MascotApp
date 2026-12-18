package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdoptionPetReport
import com.example.data.model.AdoptionStatus
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPostType
import com.example.data.model.ChatStatus
import com.example.data.model.LocationMode
import com.example.data.model.LostPetReport
import com.example.data.model.LostPetStatus
import com.example.data.model.PetSize
import com.example.data.model.PetSpecies
import com.example.data.model.PrivacyMasker
import com.example.data.model.PrivateChat
import com.example.data.model.ReportedSighting
import com.example.data.model.SightingCareStatus
import com.example.data.model.SightingStatus
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class HuellasRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Debes iniciar sesión con Google antes de continuar.")

  suspend fun syncUserProfile(user: FirebaseUser): Result<Unit> {
    val path = "users/${user.uid}"
    return try {
      val uid = requireUserId()
      check(uid == user.uid) { "Usuario autenticado no coincide." }
      val docRef = db.collection("users").document(uid)
      val existing = docRef.get().await()
      val displayName =
        (user.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Vecino MascotApp").take(60)
      val defaultAlias = PrivacyMasker.defaultAliasFrom(displayName)
      val email = (user.email ?: "").take(120)
      val photoUrl = (user.photoUrl?.toString() ?: "").take(500)

      if (existing.exists()) {
        val currentAlias = existing.getString("publicAlias")?.trim().orEmpty()
        val updates =
          mutableMapOf<String, Any>(
            "displayName" to displayName,
            "email" to email,
            "photoUrl" to photoUrl,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (currentAlias.isEmpty()) {
          updates["publicAlias"] = defaultAlias
        }
        docRef.update(updates).await()
      } else {
        val payload =
          mapOf(
            "userId" to uid,
            "displayName" to displayName,
            "publicAlias" to defaultAlias,
            "email" to email,
            "photoUrl" to photoUrl,
            "fuzzyLocationDefault" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    check(uid == userId) { "El usuario autenticado cambió." }
    val path = "users/$userId"
    emitAll(
      db.collection("users")
        .document(userId)
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) null
          else
            snapshot.toObject(
              UserProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun updatePrivacyPreferences(
    publicAlias: String,
    fuzzyLocationDefault: Boolean,
  ): Result<Unit> {
    val uid = requireUserId()
    val path = "users/$uid"
    return try {
      val cleanAlias = publicAlias.trim().take(40)
      require(cleanAlias.isNotEmpty()) { "Ingresa un alias público válido." }
      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "publicAlias" to cleanAlias,
            "fuzzyLocationDefault" to fuzzyLocationDefault,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun observeBlockedUserIds(userId: String): Flow<Set<String>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "El usuario autenticado cambió." }
    val path = "users/$userId/blocked_users"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("blocked_users")
        .snapshots()
        .map { snap -> snap.documents.mapNotNull { it.getString("blockedUid") }.toSet() }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun blockUser(blockedUid: String, reason: String = "Privacidad del usuario"): Result<Unit> {
    val uid = requireUserId()
    val path = "users/$uid/blocked_users/$blockedUid"
    return try {
      require(blockedUid.isNotBlank() && blockedUid != uid) { "Usuario a bloquear inválido." }
      db.collection("users")
        .document(uid)
        .collection("blocked_users")
        .document(blockedUid)
        .set(
          mapOf(
            "blockedUid" to blockedUid,
            "reason" to reason.trim().take(200),
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun submitSafetyReport(
    targetId: String,
    targetType: String,
    reason: String,
  ): Result<Unit> {
    var path = "safety_reports"
    return try {
      val uid = requireUserId()
      val cleanReason = reason.trim().take(300)
      require(targetId.isNotBlank()) { "Publicación inválida." }
      require(cleanReason.length >= 3) { "Describe brevemente el motivo del reporte." }
      val docRef = db.collection("safety_reports").document()
      path = docRef.path
      docRef
        .set(
          mapOf(
            "reporterUid" to uid,
            "targetId" to targetId,
            "targetType" to targetType,
            "reason" to cleanReason,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  fun observeActiveLostPets(): Flow<List<LostPetReport>> = flow {
    val uid = requireUserId()
    val path = "lost_pets"
    emitAll(
      db.collection(path)
        .whereEqualTo("status", LostPetStatus.LOST.wire)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(LostPetReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeMyLostPets(userId: String): Flow<List<LostPetReport>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "El usuario autenticado cambió." }
    val path = "lost_pets"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", userId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(LostPetReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeOpenSightings(): Flow<List<ReportedSighting>> = flow {
    val uid = requireUserId()
    val path = "reported_sightings"
    emitAll(
      db.collection(path)
        .whereEqualTo("status", SightingStatus.OPEN.wire)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(ReportedSighting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeMySightings(userId: String): Flow<List<ReportedSighting>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "El usuario autenticado cambió." }
    val path = "reported_sightings"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", userId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(ReportedSighting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun createLostPetReport(
    authorAlias: String,
    petName: String,
    species: PetSpecies,
    breedOrType: String,
    color: String,
    size: PetSize,
    characteristics: String,
    observations: String,
    photoBase64: String?,
    province: String,
    department: String,
    locality: String,
    locationMode: LocationMode,
    latitude: Double?,
    longitude: Double?,
    radiusMeters: Int,
    locationApproximate: Boolean,
  ): Result<String> {
    var docPath = "lost_pets"
    return try {
      val uid = requireUserId()
      val cleanPetName = petName.trim().take(40)
      val cleanColor = color.trim().take(60)
      val cleanChars = characteristics.trim().take(300)
      val cleanProvince = province.trim().ifEmpty { "Sin especificar" }.take(80)
      val cleanDept = department.trim().ifEmpty { "Sin especificar" }.take(80)
      val cleanLocality = locality.trim().ifEmpty { "Sin especificar" }.take(80)

      require(cleanPetName.isNotEmpty()) { "Ingresa el nombre al que responde la mascota." }
      require(cleanColor.isNotEmpty()) { "Ingresa el color principal de la mascota." }
      require(cleanChars.isNotEmpty()) { "Ingresa características identificatorias." }

      val hasValidMap =
        latitude != null &&
          longitude != null &&
          latitude in -90.0..90.0 &&
          longitude in -180.0..180.0
      val safeRadius = radiusMeters.coerceIn(100, 50000)

      val docRef = db.collection("lost_pets").document()
      docPath = docRef.path

      val rawMap =
        mutableMapOf<String, Any?>(
          "userId" to uid,
          "authorName" to authorAlias.trim().ifEmpty { "Vecino MascotApp" }.take(60),
          "petName" to cleanPetName,
          "species" to species.wire,
          "breedOrType" to breedOrType.trim().take(60).takeIf { it.isNotEmpty() },
          "color" to cleanColor,
          "size" to size.wire,
          "characteristics" to cleanChars,
          "observations" to observations.trim().take(500).takeIf { it.isNotEmpty() },
          "photoBase64" to photoBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 },
          "province" to cleanProvince,
          "department" to cleanDept,
          "locality" to cleanLocality,
          "locationMode" to locationMode.wire,
          "latitude" to if (hasValidMap) latitude else null,
          "longitude" to if (hasValidMap) longitude else null,
          "radiusMeters" to safeRadius,
          "hasMapPoint" to hasValidMap,
          "locationApproximate" to (hasValidMap && locationApproximate),
          "status" to LostPetStatus.LOST.wire,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      @Suppress("UNCHECKED_CAST")
      val payload = rawMap.filterValues { it != null } as Map<String, Any>
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun markLostPetAsFound(petId: String): Result<Unit> {
    val path = "lost_pets/$petId"
    return try {
      requireUserId()
      require(petId.isNotBlank()) { "Identificador inválido." }
      db.collection("lost_pets")
        .document(petId)
        .update(
          mapOf(
            "status" to LostPetStatus.FOUND.wire,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteLostPetReport(petId: String): Result<Unit> {
    val path = "lost_pets/$petId"
    return try {
      requireUserId()
      require(petId.isNotBlank()) { "Identificador inválido." }
      db.collection("lost_pets").document(petId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun createReportedSighting(
    authorAlias: String,
    species: PetSpecies,
    color: String,
    size: PetSize,
    careStatus: SightingCareStatus,
    details: String,
    observations: String,
    photoBase64: String,
    capturedAtMillis: Long,
    province: String,
    department: String,
    locality: String,
    latitude: Double,
    longitude: Double,
    locationApproximate: Boolean,
  ): Result<String> {
    var docPath = "reported_sightings"
    return try {
      val uid = requireUserId()
      val cleanColor = color.trim().take(60)
      val cleanDetails = details.trim().take(300)

      require(photoBase64.isNotBlank() && photoBase64.length <= 350_000) {
        "Debes tomar una foto real desde la cámara de la app."
      }
      require(capturedAtMillis > 0L) { "Marca temporal de captura inválida." }
      require(cleanColor.isNotEmpty()) { "Ingresa el color de la mascota." }
      require(cleanDetails.isNotEmpty()) { "Ingresa detalles de la mascota." }
      require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
        "Selecciona el punto aproximado en el mapa."
      }

      val docRef = db.collection("reported_sightings").document()
      docPath = docRef.path

      val rawMap =
        mutableMapOf<String, Any?>(
          "userId" to uid,
          "authorName" to authorAlias.trim().ifEmpty { "Vecino MascotApp" }.take(60),
          "species" to species.wire,
          "color" to cleanColor,
          "size" to size.wire,
          "careStatus" to careStatus.wire,
          "details" to cleanDetails,
          "observations" to observations.trim().take(500).takeIf { it.isNotEmpty() },
          "photoBase64" to photoBase64,
          "capturedWithAppCamera" to true,
          "capturedAtMillis" to capturedAtMillis,
          "province" to province.trim().take(80).takeIf { it.isNotEmpty() },
          "department" to department.trim().take(80).takeIf { it.isNotEmpty() },
          "locality" to locality.trim().take(80).takeIf { it.isNotEmpty() },
          "latitude" to latitude,
          "longitude" to longitude,
          "locationApproximate" to locationApproximate,
          "status" to SightingStatus.OPEN.wire,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      @Suppress("UNCHECKED_CAST")
      val payload = rawMap.filterValues { it != null } as Map<String, Any>
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateSightingCareStatus(
    sightingId: String,
    careStatus: SightingCareStatus,
  ): Result<Unit> {
    val path = "reported_sightings/$sightingId"
    return try {
      requireUserId()
      require(sightingId.isNotBlank()) { "Identificador inválido." }
      db.collection("reported_sightings")
        .document(sightingId)
        .update(
          mapOf(
            "careStatus" to careStatus.wire,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun markSightingResolved(sightingId: String): Result<Unit> {
    val path = "reported_sightings/$sightingId"
    return try {
      requireUserId()
      require(sightingId.isNotBlank()) { "Identificador inválido." }
      db.collection("reported_sightings")
        .document(sightingId)
        .update(
          mapOf(
            "status" to SightingStatus.RESOLVED.wire,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteSighting(sightingId: String): Result<Unit> {
    val path = "reported_sightings/$sightingId"
    return try {
      requireUserId()
      require(sightingId.isNotBlank()) { "Identificador inválido." }
      db.collection("reported_sightings").document(sightingId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- ADOPTION PETS ("En adopción" - zero public PII) ---

  fun observeAvailableAdoptionPets(): Flow<List<AdoptionPetReport>> = flow {
    val uid = requireUserId()
    val path = "adoption_pets"
    emitAll(
      db.collection(path)
        .whereEqualTo("status", AdoptionStatus.AVAILABLE.wire)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(AdoptionPetReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeMyAdoptionPets(userId: String): Flow<List<AdoptionPetReport>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "El usuario autenticado cambió." }
    val path = "adoption_pets"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", userId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(AdoptionPetReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun createAdoptionPetReport(
    authorAlias: String,
    petName: String,
    species: PetSpecies,
    situationDetails: String,
    photoBase64: String?,
    province: String,
    department: String,
    locality: String,
  ): Result<String> {
    var docPath = "adoption_pets"
    return try {
      val uid = requireUserId()
      val cleanDetails = situationDetails.trim().take(800)
      val cleanProvince = province.trim().ifEmpty { "Sin especificar" }.take(80)
      val cleanDept = department.trim().ifEmpty { "Sin especificar" }.take(80)
      val cleanLocality = locality.trim().ifEmpty { "Sin especificar" }.take(80)

      require(cleanDetails.isNotEmpty()) { "Detalla la situación de la mascota en adopción." }

      val docRef = db.collection("adoption_pets").document()
      docPath = docRef.path

      val rawMap =
        mutableMapOf<String, Any?>(
          "userId" to uid,
          "authorName" to authorAlias.trim().ifEmpty { "Vecino MascotApp" }.take(60),
          "petName" to petName.trim().take(40).takeIf { it.isNotEmpty() },
          "species" to species.wire,
          "situationDetails" to cleanDetails,
          "photoBase64" to photoBase64?.takeIf { it.isNotBlank() && it.length <= 350_000 },
          "province" to cleanProvince,
          "department" to cleanDept,
          "locality" to cleanLocality,
          "status" to AdoptionStatus.AVAILABLE.wire,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      @Suppress("UNCHECKED_CAST")
      val payload = rawMap.filterValues { it != null } as Map<String, Any>
      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun markAdoptionPetAdopted(adoptionId: String): Result<Unit> {
    val path = "adoption_pets/$adoptionId"
    return try {
      requireUserId()
      require(adoptionId.isNotBlank()) { "Identificador inválido." }
      db.collection("adoption_pets")
        .document(adoptionId)
        .update(
          mapOf(
            "status" to AdoptionStatus.ADOPTED.wire,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAdoptionPet(adoptionId: String): Result<Unit> {
    val path = "adoption_pets/$adoptionId"
    return try {
      requireUserId()
      require(adoptionId.isNotBlank()) { "Identificador inválido." }
      db.collection("adoption_pets").document(adoptionId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- PRIVATE 1-TO-1 MESSAGING (ZERO PUBLIC PII EXPOSURE) ---

  fun observeMyChats(userId: String): Flow<List<PrivateChat>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "El usuario autenticado cambió." }
    val path = "private_chats"
    emitAll(
      db.collection(path)
        .whereArrayContains("participantUids", userId)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(PrivateChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeChatMessages(chatId: String): Flow<List<ChatMessage>> = flow {
    val uid = requireUserId()
    require(chatId.isNotBlank()) { "Conversación inválida." }
    val path = "private_chats/$chatId/messages"
    emitAll(
      db.collection("private_chats")
        .document(chatId)
        .collection("messages")
        .whereArrayContains("participantUids", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun openOrCreatePrivateChat(
    postId: String,
    postType: ChatPostType,
    postTitle: String,
    ownerUid: String,
    ownerAlias: String,
    requesterAlias: String,
    careStatus: String,
  ): Result<String> {
    var docPath = "private_chats"
    return try {
      val uid = requireUserId()
      require(postId.isNotBlank()) { "Publicación inválida." }
      require(ownerUid.isNotBlank() && ownerUid != uid) {
        "No puedes iniciar un chat contigo mismo."
      }

      // Query scoped by participantUids + postId so we never hit get() on non-existent docs
      val existingQuery =
        db.collection("private_chats")
          .whereArrayContains("participantUids", uid)
          .whereEqualTo("postId", postId)
          .get()
          .await()
      val existingMatch =
        existingQuery.documents.firstOrNull {
          it.getString("postType") == postType.wire &&
            it.getString("ownerUid") == ownerUid
        }
      if (existingMatch != null) {
        return Result.success(existingMatch.id)
      }

      val chatId = "${postType.wire}_${postId}_${uid}".take(120)
      val docRef = db.collection("private_chats").document(chatId)
      docPath = docRef.path

      val payload =
        mapOf(
          "postId" to postId,
          "postType" to postType.wire,
          "postTitle" to postTitle.trim().ifEmpty { "Mascota" }.take(80),
          "ownerUid" to ownerUid,
          "requesterUid" to uid,
          "participantUids" to listOf(ownerUid, uid),
          "ownerAlias" to ownerAlias.trim().ifEmpty { "Publicante" }.take(40),
          "requesterAlias" to requesterAlias.trim().ifEmpty { "Vecino MascotApp" }.take(40),
          "careStatus" to careStatus,
          "lastMessagePreview" to "Conversación privada iniciada",
          "lastSenderUid" to uid,
          "status" to ChatStatus.ACTIVE.wire,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )

      docRef.set(payload).await()
      Result.success(chatId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun sendChatMessage(
    chat: PrivateChat,
    senderAlias: String,
    text: String,
  ): Result<Unit> {
    var docPath = "private_chats/${chat.id}/messages"
    return try {
      val uid = requireUserId()
      val cleanText = text.trim().take(500)
      require(cleanText.isNotEmpty()) { "Escribe un mensaje antes de enviar." }
      require(uid in chat.participantUids && chat.participantUids.size == 2) {
        "No tienes acceso a esta conversación."
      }
      require(chat.statusEnum() == ChatStatus.ACTIVE) {
        "Esta conversación fue cerrada."
      }

      val chatRef = db.collection("private_chats").document(chat.id)
      val msgRef = chatRef.collection("messages").document()
      docPath = msgRef.path

      val msgPayload =
        mapOf(
          "chatId" to chat.id,
          "senderUid" to uid,
          "senderAlias" to senderAlias.trim().ifEmpty { "Vecino MascotApp" }.take(40),
          "participantUids" to chat.participantUids,
          "text" to cleanText,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      msgRef.set(msgPayload).await()

      chatRef
        .update(
          mapOf(
            "lastMessagePreview" to cleanText.take(180),
            "lastSenderUid" to uid,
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

  suspend fun closeChat(chatId: String): Result<Unit> {
    val path = "private_chats/$chatId"
    return try {
      requireUserId()
      db.collection("private_chats")
        .document(chatId)
        .update(
          mapOf(
            "status" to ChatStatus.CLOSED.wire,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAllMyData(): Result<Unit> {
    val uid = requireUserId()
    val path = "users/$uid"
    return try {
      val lostPets = db.collection("lost_pets").whereEqualTo("userId", uid).get().await()
      for (doc in lostPets.documents) {
        doc.reference.delete().await()
      }
      val sightings = db.collection("reported_sightings").whereEqualTo("userId", uid).get().await()
      for (doc in sightings.documents) {
        doc.reference.delete().await()
      }
      val adoptions = db.collection("adoption_pets").whereEqualTo("userId", uid).get().await()
      for (doc in adoptions.documents) {
        doc.reference.delete().await()
      }
      val chats =
        db.collection("private_chats").whereArrayContains("participantUids", uid).get().await()
      for (chatDoc in chats.documents) {
        val msgs =
          chatDoc.reference
            .collection("messages")
            .whereArrayContains("participantUids", uid)
            .get()
            .await()
        for (m in msgs.documents) {
          m.reference.delete().await()
        }
        chatDoc.reference.delete().await()
      }
      val blocked =
        db.collection("users").document(uid).collection("blocked_users").get().await()
      for (b in blocked.documents) {
        b.reference.delete().await()
      }
      db.collection("users").document(uid).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
