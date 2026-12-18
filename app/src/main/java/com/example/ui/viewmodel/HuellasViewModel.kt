package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdoptionFilters
import com.example.data.model.AdoptionPetReport
import com.example.data.model.ChatMessage
import com.example.data.model.ChatPostType
import com.example.data.model.GeoPointData
import com.example.data.model.LocationMode
import com.example.data.model.LostPetFilters
import com.example.data.model.LostPetReport
import com.example.data.model.PetSize
import com.example.data.model.PetSpecies
import com.example.data.model.PrivacyMasker
import com.example.data.model.PrivateChat
import com.example.data.model.ReportedSighting
import com.example.data.model.SightingCareStatus
import com.example.data.model.UserProfile
import com.example.data.model.distanceMeters
import com.example.data.remote.HuellasRepository
import com.example.util.LocationHelper
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class LostPetWithDistance(
  val report: LostPetReport,
  val distanceMeters: Double?,
)

data class SightingWithDistance(
  val sighting: ReportedSighting,
  val distanceMeters: Double?,
)

class HuellasViewModel(
  private val repository: HuellasRepository,
  val currentUserId: String,
  val currentUserName: String,
) : ViewModel() {

  private val _filters = MutableStateFlow(LostPetFilters())
  val filters: StateFlow<LostPetFilters> = _filters.asStateFlow()

  private val _sightingFilters = MutableStateFlow(LostPetFilters())
  val sightingFilters: StateFlow<LostPetFilters> = _sightingFilters.asStateFlow()

  private val _adoptionFilters = MutableStateFlow(AdoptionFilters())
  val adoptionFilters: StateFlow<AdoptionFilters> = _adoptionFilters.asStateFlow()

  private val _userLocation = MutableStateFlow<GeoPointData?>(null)
  val userLocation: StateFlow<GeoPointData?> = _userLocation.asStateFlow()

  private val _isFetchingLocation = MutableStateFlow(false)
  val isFetchingLocation: StateFlow<Boolean> = _isFetchingLocation.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  val userProfile: StateFlow<UserProfile?> =
    repository
      .observeUserProfile(currentUserId)
      .catch { error ->
        val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
        Log.w(TAG, "Error observing user profile", firestoreError ?: error)
        emit(null)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
      )

  val effectiveAlias: StateFlow<String> =
    userProfile
      .map { profile ->
        profile?.effectiveAlias() ?: PrivacyMasker.defaultAliasFrom(currentUserName)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PrivacyMasker.defaultAliasFrom(currentUserName),
      )

  val fuzzyLocationDefault: StateFlow<Boolean> =
    userProfile
      .map { it?.fuzzyLocationDefault ?: true }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = true,
      )

  val blockedUserIds: StateFlow<Set<String>> =
    repository
      .observeBlockedUserIds(currentUserId)
      .catch { error ->
        val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
        Log.w(TAG, "Error observing blocked users", firestoreError ?: error)
        emit(emptySet())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptySet(),
      )

  val activeLostPetsState: StateFlow<UiState<List<LostPetReport>>> =
    repository
      .observeActiveLostPets()
      .map<List<LostPetReport>, UiState<List<LostPetReport>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing active lost pets", rootError)
        emit(UiState.Error(rootError.message ?: "No se pudieron cargar las mascotas perdidas"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val myLostPetsState: StateFlow<UiState<List<LostPetReport>>> =
    repository
      .observeMyLostPets(currentUserId)
      .map<List<LostPetReport>, UiState<List<LostPetReport>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing my lost pets", rootError)
        emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus publicaciones"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val openSightingsState: StateFlow<UiState<List<ReportedSighting>>> =
    repository
      .observeOpenSightings()
      .map<List<ReportedSighting>, UiState<List<ReportedSighting>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing open sightings", rootError)
        emit(UiState.Error(rootError.message ?: "No se pudieron cargar los avistamientos"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val mySightingsState: StateFlow<UiState<List<ReportedSighting>>> =
    repository
      .observeMySightings(currentUserId)
      .map<List<ReportedSighting>, UiState<List<ReportedSighting>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing my sightings", rootError)
        emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus avistamientos"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val availableAdoptionsState: StateFlow<UiState<List<AdoptionPetReport>>> =
    repository
      .observeAvailableAdoptionPets()
      .map<List<AdoptionPetReport>, UiState<List<AdoptionPetReport>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing adoption pets", rootError)
        emit(UiState.Error(rootError.message ?: "No se pudieron cargar las mascotas en adopción"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val myAdoptionsState: StateFlow<UiState<List<AdoptionPetReport>>> =
    repository
      .observeMyAdoptionPets(currentUserId)
      .map<List<AdoptionPetReport>, UiState<List<AdoptionPetReport>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing my adoption pets", rootError)
        emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus publicaciones en adopción"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val myChatsState: StateFlow<UiState<List<PrivateChat>>> =
    combine(
      repository
        .observeMyChats(currentUserId)
        .map<List<PrivateChat>, UiState<List<PrivateChat>>> { UiState.Success(it) }
        .catch { error ->
          val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing chats", rootError)
          emit(UiState.Error(rootError.message ?: "No se pudieron cargar los chats privados"))
        },
      blockedUserIds,
    ) { chatState, blocked ->
      when (chatState) {
        is UiState.Success ->
          UiState.Success(
            chatState.data.filter { chat ->
              val otherUid = if (chat.ownerUid == currentUserId) chat.requesterUid else chat.ownerUid
              otherUid !in blocked
            }
          )
        else -> chatState
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val filteredLostPets: StateFlow<UiState<List<LostPetWithDistance>>> =
    combine(activeLostPetsState, _filters, _userLocation, blockedUserIds) {
      state,
      filter,
      location,
      blocked ->
      when (state) {
        is UiState.Loading -> UiState.Loading
        is UiState.Error -> UiState.Error(state.message)
        is UiState.Success -> {
          val query = filter.queryText.trim().lowercase()
          val maxDistMeters = filter.maxRadiusKm * 1000.0
          val mapped =
            state.data
              .filter { it.userId !in blocked }
              .map { report ->
                val dist =
                  if (location != null && report.latitude != null && report.longitude != null) {
                    distanceMeters(
                      location.latitude,
                      location.longitude,
                      report.latitude,
                      report.longitude,
                    )
                  } else {
                    null
                  }
                LostPetWithDistance(report, dist)
              }
              .filter { item ->
                val r = item.report
                val matchesQuery =
                  query.isEmpty() ||
                    r.petName.lowercase().contains(query) ||
                    r.color.lowercase().contains(query) ||
                    r.breedOrType.lowercase().contains(query) ||
                    r.characteristics.lowercase().contains(query) ||
                    r.locality.lowercase().contains(query)
                val matchesSpecies = filter.species == null || r.speciesEnum() == filter.species
                val matchesSize = filter.size == null || r.sizeEnum() == filter.size
                val matchesProvince =
                  filter.province.isBlank() || r.province.equals(filter.province, ignoreCase = true)
                val matchesDept =
                  filter.department.isBlank() ||
                    r.department.equals(filter.department, ignoreCase = true)
                val matchesLocality =
                  filter.locality.isBlank() ||
                    r.locality.equals(filter.locality, ignoreCase = true)
                val matchesNearMe =
                  if (!filter.nearMeOnly || location == null) {
                    true
                  } else {
                    item.distanceMeters != null && item.distanceMeters <= maxDistMeters
                  }

                matchesQuery &&
                  matchesSpecies &&
                  matchesSize &&
                  matchesProvince &&
                  matchesDept &&
                  matchesLocality &&
                  matchesNearMe
              }
              .let { list ->
                if (filter.nearMeOnly && location != null) {
                  list.sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
                } else {
                  list
                }
              }
          UiState.Success(mapped)
        }
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val nearbyLostPets: StateFlow<List<LostPetWithDistance>> =
    combine(activeLostPetsState, _userLocation, blockedUserIds) { state, location, blocked ->
      if (state !is UiState.Success || location == null) {
        emptyList()
      } else {
        state.data
          .filter { it.userId !in blocked }
          .mapNotNull { report ->
            val lat = report.latitude ?: return@mapNotNull null
            val lng = report.longitude ?: return@mapNotNull null
            val dist = distanceMeters(location.latitude, location.longitude, lat, lng)
            LostPetWithDistance(report, dist)
          }
          .filter { (it.distanceMeters ?: Double.MAX_VALUE) <= 25_000.0 }
          .sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
          .take(8)
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  val filteredSightings: StateFlow<UiState<List<SightingWithDistance>>> =
    combine(openSightingsState, _sightingFilters, _userLocation, blockedUserIds) {
      state,
      filter,
      location,
      blocked ->
      when (state) {
        is UiState.Loading -> UiState.Loading
        is UiState.Error -> UiState.Error(state.message)
        is UiState.Success -> {
          val query = filter.queryText.trim().lowercase()
          val maxDistMeters = filter.maxRadiusKm * 1000.0
          val mapped =
            state.data
              .filter { it.userId !in blocked }
              .map { sighting ->
                val dist =
                  location?.let {
                    distanceMeters(it.latitude, it.longitude, sighting.latitude, sighting.longitude)
                  }
                SightingWithDistance(sighting, dist)
              }
              .filter { item ->
                val s = item.sighting
                val matchesQuery =
                  query.isEmpty() ||
                    s.color.lowercase().contains(query) ||
                    s.details.lowercase().contains(query) ||
                    s.observations.lowercase().contains(query) ||
                    s.locality.lowercase().contains(query)
                val matchesSpecies = filter.species == null || s.speciesEnum() == filter.species
                val matchesSheltered =
                  !filter.shelteredOnly || s.careStatusEnum() == SightingCareStatus.SHELTERED_AT_HOME
                val matchesProvince =
                  filter.province.isBlank() || s.province.equals(filter.province, ignoreCase = true)
                val matchesDept =
                  filter.department.isBlank() ||
                    s.department.equals(filter.department, ignoreCase = true)
                val matchesLocality =
                  filter.locality.isBlank() ||
                    s.locality.equals(filter.locality, ignoreCase = true)
                val matchesNearMe =
                  if (!filter.nearMeOnly || location == null) {
                    true
                  } else {
                    item.distanceMeters != null && item.distanceMeters <= maxDistMeters
                  }

                matchesQuery &&
                  matchesSpecies &&
                  matchesSheltered &&
                  matchesProvince &&
                  matchesDept &&
                  matchesLocality &&
                  matchesNearMe
              }
              .let { list ->
                if (filter.nearMeOnly && location != null) {
                  list.sortedBy { it.distanceMeters ?: Double.MAX_VALUE }
                } else {
                  list
                }
              }
          UiState.Success(mapped)
        }
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val filteredAdoptions: StateFlow<UiState<List<AdoptionPetReport>>> =
    combine(availableAdoptionsState, _adoptionFilters, blockedUserIds) {
      state,
      filter,
      blocked ->
      when (state) {
        is UiState.Loading -> UiState.Loading
        is UiState.Error -> UiState.Error(state.message)
        is UiState.Success -> {
          val query = filter.queryText.trim().lowercase()
          val mapped =
            state.data
              .filter { it.userId !in blocked }
              .filter { item ->
                val matchesQuery =
                  query.isEmpty() ||
                    item.petName.lowercase().contains(query) ||
                    item.situationDetails.lowercase().contains(query) ||
                    item.locality.lowercase().contains(query) ||
                    item.department.lowercase().contains(query) ||
                    item.province.lowercase().contains(query)
                val matchesSpecies =
                  filter.species == null || item.speciesEnum() == filter.species
                val matchesProvince =
                  filter.province.isBlank() ||
                    item.province.equals(filter.province, ignoreCase = true)
                val matchesDept =
                  filter.department.isBlank() ||
                    item.department.equals(filter.department, ignoreCase = true)
                val matchesLocality =
                  filter.locality.isBlank() ||
                    item.locality.equals(filter.locality, ignoreCase = true)
                matchesQuery &&
                  matchesSpecies &&
                  matchesProvince &&
                  matchesDept &&
                  matchesLocality
              }
          UiState.Success(mapped)
        }
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  fun observeChatMessages(chatId: String): Flow<UiState<List<ChatMessage>>> =
    repository
      .observeChatMessages(chatId)
      .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = unwrapFirestoreErrorOrThrowCancellation(error)
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing chat messages", rootError)
        emit(UiState.Error(rootError.message ?: "No se pudieron cargar los mensajes"))
      }

  fun syncProfile(user: FirebaseUser) {
    viewModelScope.launch { repository.syncUserProfile(user) }
  }

  fun refreshUserLocation(context: Context, activateNearMeFilter: Boolean = false) {
    viewModelScope.launch {
      _isFetchingLocation.value = true
      val loc = LocationHelper.fetchCurrentLocation(context)
      _isFetchingLocation.value = false
      if (loc != null) {
        _userLocation.value = loc
        if (activateNearMeFilter) {
          _filters.update { it.copy(nearMeOnly = true) }
        }
      } else {
        _snackbarMessage.value =
          "No pudimos obtener tu ubicación actual. Verifica que el GPS esté activo."
      }
    }
  }

  fun updateLostPetFilters(transform: (LostPetFilters) -> LostPetFilters) {
    _filters.update(transform)
  }

  fun resetLostPetFilters() {
    _filters.value = LostPetFilters()
  }

  fun updateSightingFilters(transform: (LostPetFilters) -> LostPetFilters) {
    _sightingFilters.update(transform)
  }

  fun resetSightingFilters() {
    _sightingFilters.value = LostPetFilters()
  }

  fun updateAdoptionFilters(transform: (AdoptionFilters) -> AdoptionFilters) {
    _adoptionFilters.update(transform)
  }

  fun resetAdoptionFilters() {
    _adoptionFilters.value = AdoptionFilters()
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun showMessage(msg: String) {
    _snackbarMessage.value = msg
  }

  suspend fun publishLostPet(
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
    protectExactAddress: Boolean,
  ): Result<String> {
    _isSubmitting.value = true
    val finalCoords =
      if (latitude != null && longitude != null) {
        if (protectExactAddress) LocationHelper.obscureCoordinates(latitude, longitude)
        else GeoPointData(latitude, longitude)
      } else null

    val result =
      repository.createLostPetReport(
        authorAlias = effectiveAlias.value,
        petName = petName,
        species = species,
        breedOrType = breedOrType,
        color = color,
        size = size,
        characteristics = characteristics,
        observations = observations,
        photoBase64 = photoBase64,
        province = province,
        department = department,
        locality = locality,
        locationMode = locationMode,
        latitude = finalCoords?.latitude,
        longitude = finalCoords?.longitude,
        radiusMeters = radiusMeters,
        locationApproximate = protectExactAddress && finalCoords != null,
      )
    _isSubmitting.value = false
    return result
  }

  suspend fun publishSighting(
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
    protectExactAddress: Boolean,
  ): Result<String> {
    _isSubmitting.value = true
    val shouldObscure =
      protectExactAddress || careStatus == SightingCareStatus.SHELTERED_AT_HOME
    val finalPoint =
      if (shouldObscure) LocationHelper.obscureCoordinates(latitude, longitude)
      else GeoPointData(latitude, longitude)

    val result =
      repository.createReportedSighting(
        authorAlias = effectiveAlias.value,
        species = species,
        color = color,
        size = size,
        careStatus = careStatus,
        details = details,
        observations = observations,
        photoBase64 = photoBase64,
        capturedAtMillis = capturedAtMillis,
        province = province,
        department = department,
        locality = locality,
        latitude = finalPoint.latitude,
        longitude = finalPoint.longitude,
        locationApproximate = shouldObscure,
      )
    _isSubmitting.value = false
    return result
  }

  fun markLostPetFound(petId: String) {
    viewModelScope.launch {
      val result = repository.markLostPetAsFound(petId)
      _snackbarMessage.value =
        if (result.isSuccess) "¡Qué alegría! Mascota marcada como encontrada."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar el estado."
    }
  }

  fun deleteLostPet(petId: String) {
    viewModelScope.launch {
      val result = repository.deleteLostPetReport(petId)
      _snackbarMessage.value =
        if (result.isSuccess) "Publicación eliminada."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar."
    }
  }

  fun updateSightingCareStatus(sightingId: String, careStatus: SightingCareStatus) {
    viewModelScope.launch {
      val result = repository.updateSightingCareStatus(sightingId, careStatus)
      _snackbarMessage.value =
        if (result.isSuccess) {
          if (careStatus == SightingCareStatus.SHELTERED_AT_HOME) {
            "Actualizado: resguardada en hogar temporal."
          } else {
            "Actualizado: visto en la calle."
          }
        } else {
          result.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar el estado."
        }
    }
  }

  fun markSightingResolved(sightingId: String) {
    viewModelScope.launch {
      val result = repository.markSightingResolved(sightingId)
      _snackbarMessage.value =
        if (result.isSuccess) "Reporte marcado como reunido / resuelto."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar."
    }
  }

  fun deleteSighting(sightingId: String) {
    viewModelScope.launch {
      val result = repository.deleteSighting(sightingId)
      _snackbarMessage.value =
        if (result.isSuccess) "Reporte eliminado."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar."
    }
  }

  suspend fun openOrCreateChatForLostPet(report: LostPetReport): Result<String> {
    return repository.openOrCreatePrivateChat(
      postId = report.id,
      postType = ChatPostType.LOST_PET,
      postTitle = report.petName,
      ownerUid = report.userId,
      ownerAlias = report.authorName,
      requesterAlias = effectiveAlias.value,
      careStatus = "LOST",
    )
  }

  suspend fun openOrCreateChatForSighting(sighting: ReportedSighting): Result<String> {
    val label = "${sighting.speciesEnum().label} · ${sighting.color}"
    return repository.openOrCreatePrivateChat(
      postId = sighting.id,
      postType = ChatPostType.SIGHTING,
      postTitle = label,
      ownerUid = sighting.userId,
      ownerAlias = sighting.authorName,
      requesterAlias = effectiveAlias.value,
      careStatus = sighting.careStatusEnum().wire,
    )
  }

  suspend fun publishAdoptionPet(
    petName: String,
    species: PetSpecies,
    situationDetails: String,
    photoBase64: String?,
    province: String,
    department: String,
    locality: String,
  ): Result<String> {
    _isSubmitting.value = true
    val result =
      repository.createAdoptionPetReport(
        authorAlias = effectiveAlias.value,
        petName = petName,
        species = species,
        situationDetails = situationDetails,
        photoBase64 = photoBase64,
        province = province,
        department = department,
        locality = locality,
      )
    _isSubmitting.value = false
    return result
  }

  fun markAdoptionPetAdopted(adoptionId: String) {
    viewModelScope.launch {
      val result = repository.markAdoptionPetAdopted(adoptionId)
      _snackbarMessage.value =
        if (result.isSuccess) "¡Qué hermosa noticia! Mascota marcada como adoptada."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar."
    }
  }

  fun deleteAdoptionPet(adoptionId: String) {
    viewModelScope.launch {
      val result = repository.deleteAdoptionPet(adoptionId)
      _snackbarMessage.value =
        if (result.isSuccess) "Publicación en adopción eliminada."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar."
    }
  }

  suspend fun openOrCreateChatForAdoption(adoption: AdoptionPetReport): Result<String> {
    return repository.openOrCreatePrivateChat(
      postId = adoption.id,
      postType = ChatPostType.ADOPTION,
      postTitle = "${adoption.displayTitle()} (${adoption.speciesEnum().label})",
      ownerUid = adoption.userId,
      ownerAlias = adoption.authorName,
      requesterAlias = effectiveAlias.value,
      careStatus = "ADOPTION",
    )
  }

  suspend fun sendChatMessage(chat: PrivateChat, text: String): Result<Unit> {
    return repository.sendChatMessage(
      chat = chat,
      senderAlias = effectiveAlias.value,
      text = text,
    )
  }

  fun closeChat(chatId: String) {
    viewModelScope.launch {
      val result = repository.closeChat(chatId)
      _snackbarMessage.value =
        if (result.isSuccess) "Conversación cerrada por seguridad."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo cerrar el chat."
    }
  }

  fun updatePrivacyPreferences(publicAlias: String, fuzzyLocationDefault: Boolean) {
    viewModelScope.launch {
      val result = repository.updatePrivacyPreferences(publicAlias, fuzzyLocationDefault)
      _snackbarMessage.value =
        if (result.isSuccess) "Preferencias de privacidad guardadas."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo guardar."
    }
  }

  fun blockUser(targetUid: String, reason: String = "Bloqueado por privacidad") {
    viewModelScope.launch {
      val result = repository.blockUser(targetUid, reason)
      _snackbarMessage.value =
        if (result.isSuccess) "Usuario bloqueado. Ya no verás sus publicaciones ni chats."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo bloquear al usuario."
    }
  }

  fun reportContent(targetId: String, targetType: String, reason: String) {
    viewModelScope.launch {
      val result = repository.submitSafetyReport(targetId, targetType, reason)
      _snackbarMessage.value =
        if (result.isSuccess) "Reporte de seguridad enviado. Gracias por cuidar la comunidad."
        else result.exceptionOrNull()?.localizedMessage ?: "No se pudo enviar el reporte."
    }
  }

  suspend fun deleteAllMyData(): Result<Unit> {
    _isSubmitting.value = true
    val result = repository.deleteAllMyData()
    _isSubmitting.value = false
    return result
  }

  private fun unwrapFirestoreErrorOrThrowCancellation(error: Throwable): FirebaseFirestoreException? {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    return firestoreError
  }

  private companion object {
    const val TAG = "MascotAppVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
