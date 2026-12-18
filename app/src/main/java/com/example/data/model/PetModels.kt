package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PetSpecies(val wire: String, val label: String) {
  PERRO("PERRO", "Perro"),
  GATO("GATO", "Gato"),
  OTRO("OTRO", "Otros");

  companion object {
    fun fromWire(value: String?): PetSpecies =
      entries.firstOrNull { it.wire == value } ?: PERRO
  }
}

enum class PetSize(val wire: String, val label: String) {
  PEQUENO("PEQUENO", "Pequeño"),
  MEDIANO("MEDIANO", "Mediano"),
  GRANDE("GRANDE", "Grande");

  companion object {
    fun fromWire(value: String?): PetSize =
      entries.firstOrNull { it.wire == value } ?: MEDIANO
  }
}

enum class LocationMode(val wire: String, val label: String) {
  ZONE("ZONE", "Provincia / Localidad"),
  MAP("MAP", "Rango en Mapa"),
  BOTH("BOTH", "Zona y Mapa");

  companion object {
    fun fromWire(value: String?): LocationMode =
      entries.firstOrNull { it.wire == value } ?: BOTH
  }
}

enum class LostPetStatus(val wire: String, val label: String) {
  LOST("LOST", "Perdida"),
  FOUND("FOUND", "Encontrada");

  companion object {
    fun fromWire(value: String?): LostPetStatus =
      entries.firstOrNull { it.wire == value } ?: LOST
  }
}

enum class SightingStatus(val wire: String, val label: String) {
  OPEN("OPEN", "Avistamiento activo"),
  RESOLVED("RESOLVED", "Resuelto");

  companion object {
    fun fromWire(value: String?): SightingStatus =
      entries.firstOrNull { it.wire == value } ?: OPEN
  }
}

enum class SightingCareStatus(val wire: String, val label: String) {
  IN_STREET("IN_STREET", "Visto en la calle"),
  SHELTERED_AT_HOME("SHELTERED_AT_HOME", "Resguardado en hogar temporal");

  companion object {
    fun fromWire(value: String?): SightingCareStatus =
      entries.firstOrNull { it.wire == value } ?: IN_STREET
  }
}

enum class AdoptionStatus(val wire: String, val label: String) {
  AVAILABLE("AVAILABLE", "En adopción"),
  ADOPTED("ADOPTED", "Adoptada");

  companion object {
    fun fromWire(value: String?): AdoptionStatus =
      entries.firstOrNull { it.wire == value } ?: AVAILABLE
  }
}

enum class ChatPostType(val wire: String) {
  LOST_PET("LOST_PET"),
  SIGHTING("SIGHTING"),
  ADOPTION("ADOPTION");

  companion object {
    fun fromWire(value: String?): ChatPostType =
      entries.firstOrNull { it.wire == value } ?: LOST_PET
  }
}

enum class ChatStatus(val wire: String) {
  ACTIVE("ACTIVE"),
  CLOSED("CLOSED");

  companion object {
    fun fromWire(value: String?): ChatStatus =
      entries.firstOrNull { it.wire == value } ?: ACTIVE
  }
}

object PrivacyMasker {
  fun defaultAliasFrom(fullName: String?): String {
    val clean = fullName?.trim().orEmpty()
    if (clean.isEmpty()) return "Vecino MascotApp"
    val parts = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
      parts.size >= 2 -> "${parts.first()} ${parts[1].first().uppercaseChar()}.".take(40)
      else -> parts.first().take(40)
    }
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val publicAlias: String = "",
  val email: String = "",
  val photoUrl: String = "",
  val fuzzyLocationDefault: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun effectiveAlias(): String =
    publicAlias.trim().ifEmpty { PrivacyMasker.defaultAliasFrom(displayName) }
}

@Keep
@IgnoreExtraProperties
data class LostPetReport(
  @DocumentId val id: String = "",
  val userId: String = "",
  val authorName: String = "",
  val petName: String = "",
  val species: String = PetSpecies.PERRO.wire,
  val breedOrType: String = "",
  val color: String = "",
  val size: String = PetSize.MEDIANO.wire,
  val characteristics: String = "",
  val observations: String = "",
  val contactNote: String = "",
  val photoBase64: String = "",
  val province: String = "",
  val department: String = "",
  val locality: String = "",
  val locationMode: String = LocationMode.BOTH.wire,
  val latitude: Double? = null,
  val longitude: Double? = null,
  val radiusMeters: Long = 1500L,
  val hasMapPoint: Boolean = false,
  val locationApproximate: Boolean = false,
  val status: String = LostPetStatus.LOST.wire,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun speciesEnum(): PetSpecies = PetSpecies.fromWire(species)
  fun sizeEnum(): PetSize = PetSize.fromWire(size)
  fun locationModeEnum(): LocationMode = LocationMode.fromWire(locationMode)
  fun statusEnum(): LostPetStatus = LostPetStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class ReportedSighting(
  @DocumentId val id: String = "",
  val userId: String = "",
  val authorName: String = "",
  val species: String = PetSpecies.PERRO.wire,
  val color: String = "",
  val size: String = PetSize.MEDIANO.wire,
  val careStatus: String = SightingCareStatus.IN_STREET.wire,
  val details: String = "",
  val observations: String = "",
  val contactNote: String = "",
  val photoBase64: String = "",
  val capturedWithAppCamera: Boolean = false,
  val capturedAtMillis: Long = 0L,
  val province: String = "",
  val department: String = "",
  val locality: String = "",
  val latitude: Double = 0.0,
  val longitude: Double = 0.0,
  val locationApproximate: Boolean = false,
  val status: String = SightingStatus.OPEN.wire,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun speciesEnum(): PetSpecies = PetSpecies.fromWire(species)
  fun sizeEnum(): PetSize = PetSize.fromWire(size)
  fun careStatusEnum(): SightingCareStatus = SightingCareStatus.fromWire(careStatus)
  fun statusEnum(): SightingStatus = SightingStatus.fromWire(status)
}

@Keep
@IgnoreExtraProperties
data class AdoptionPetReport(
  @DocumentId val id: String = "",
  val userId: String = "",
  val authorName: String = "",
  val petName: String = "",
  val species: String = PetSpecies.PERRO.wire,
  val situationDetails: String = "",
  val photoBase64: String = "",
  val province: String = "",
  val department: String = "",
  val locality: String = "",
  val status: String = AdoptionStatus.AVAILABLE.wire,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun speciesEnum(): PetSpecies = PetSpecies.fromWire(species)
  fun statusEnum(): AdoptionStatus = AdoptionStatus.fromWire(status)
  fun displayTitle(): String =
    petName.trim().ifEmpty { "${speciesEnum().label} en adopción" }
}

@Keep
@IgnoreExtraProperties
data class PrivateChat(
  @DocumentId val id: String = "",
  val postId: String = "",
  val postType: String = ChatPostType.LOST_PET.wire,
  val postTitle: String = "",
  val ownerUid: String = "",
  val requesterUid: String = "",
  val participantUids: List<String> = emptyList(),
  val ownerAlias: String = "",
  val requesterAlias: String = "",
  val careStatus: String = "LOST",
  val lastMessagePreview: String = "",
  val lastSenderUid: String = "",
  val status: String = ChatStatus.ACTIVE.wire,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun postTypeEnum(): ChatPostType = ChatPostType.fromWire(postType)
  fun statusEnum(): ChatStatus = ChatStatus.fromWire(status)
  fun otherPartyAlias(myUid: String): String =
    if (myUid == ownerUid) requesterAlias.ifEmpty { "Vecino" }
    else ownerAlias.ifEmpty { "Publicante" }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val chatId: String = "",
  val senderUid: String = "",
  val senderAlias: String = "",
  val participantUids: List<String> = emptyList(),
  val text: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

data class GeoPointData(
  val latitude: Double,
  val longitude: Double,
)

data class LostPetFilters(
  val queryText: String = "",
  val species: PetSpecies? = null,
  val size: PetSize? = null,
  val province: String = "",
  val department: String = "",
  val locality: String = "",
  val nearMeOnly: Boolean = false,
  val maxRadiusKm: Int = 15,
  val shelteredOnly: Boolean = false,
)

data class AdoptionFilters(
  val queryText: String = "",
  val species: PetSpecies? = null,
  val province: String = "",
  val department: String = "",
  val locality: String = "",
)

