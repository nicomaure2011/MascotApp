package com.example.data.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class DepartmentData(
  val name: String,
  val localities: List<String>,
)

data class ProvinceData(
  val name: String,
  val center: GeoPointData,
  val departments: List<DepartmentData>,
)

object ArgentinaLocations {
  val defaultCenter = GeoPointData(-34.6037, -58.3816)

  val provinces: List<ProvinceData> =
    listOf(
      ProvinceData(
        name = "Ciudad Autónoma de Buenos Aires",
        center = GeoPointData(-34.6037, -58.3816),
        departments =
          listOf(
            DepartmentData("Comuna 1", listOf("Retiro", "San Nicolás", "Puerto Madero", "San Telmo", "Montserrat", "Constitución")),
            DepartmentData("Comuna 2", listOf("Recoleta")),
            DepartmentData("Comuna 3", listOf("Balvanera", "San Cristóbal")),
            DepartmentData("Comuna 4", listOf("La Boca", "Barracas", "Parque Patricios", "Nueva Pompeya")),
            DepartmentData("Comuna 5", listOf("Almagro", "Boedo")),
            DepartmentData("Comuna 6", listOf("Caballito")),
            DepartmentData("Comuna 7", listOf("Flores", "Parque Chacabuco")),
            DepartmentData("Comuna 8", listOf("Villa Soldati", "Villa Riachuelo", "Villa Lugano")),
            DepartmentData("Comuna 9", listOf("Liniers", "Mataderos", "Parque Avellaneda")),
            DepartmentData("Comuna 10", listOf("Villa Real", "Monte Castro", "Versalles", "Floresta", "Vélez Sarsfield", "Villa Luro")),
            DepartmentData("Comuna 11", listOf("Villa General Mitre", "Villa Devoto", "Villa del Parque", "Villa Santa Rita")),
            DepartmentData("Comuna 12", listOf("Coghlan", "Saavedra", "Villa Urquiza", "Villa Pueyrredón")),
            DepartmentData("Comuna 13", listOf("Núñez", "Belgrano", "Colegiales")),
            DepartmentData("Comuna 14", listOf("Palermo")),
            DepartmentData("Comuna 15", listOf("Chacarita", "Villa Crespo", "La Paternal", "Villa Ortúzar", "Agronomía", "Parque Chas")),
          ),
      ),
      ProvinceData(
        name = "Buenos Aires",
        center = GeoPointData(-34.9205, -57.9536),
        departments =
          listOf(
            DepartmentData("La Plata", listOf("Centro", "Tolosa", "City Bell", "Villa Elisa", "Gonnet", "Los Hornos")),
            DepartmentData("Vicente López", listOf("Olivos", "Florida", "Munro", "La Lucila", "Villa Martelli")),
            DepartmentData("San Isidro", listOf("San Isidro", "Martínez", "Acassuso", "Beccar", "Boulogne")),
            DepartmentData("Tigre", listOf("Tigre", "Don Torcuato", "General Pacheco", "Nordelta", "Benavídez")),
            DepartmentData("Avellaneda", listOf("Avellaneda", "Wilde", "Sarandí", "Gerli", "Dock Sud")),
            DepartmentData("Lanús", listOf("Lanús Oeste", "Lanús Este", "Remedios de Escalada", "Valentín Alsina")),
            DepartmentData("Lomas de Zamora", listOf("Lomas de Zamora", "Banfield", "Temperley", "Turdera")),
            DepartmentData("Quilmes", listOf("Quilmes", "Bernal", "Ezpeleta", "San Francisco Solano")),
            DepartmentData("Morón", listOf("Morón", "Haedo", "Castelar", "El Palomar")),
            DepartmentData("General Pueyrredón", listOf("Mar del Plata", "Batán", "Sierra de los Padres")),
            DepartmentData("Bahía Blanca", listOf("Bahía Blanca", "Ingeniero White", "General Daniel Cerri")),
          ),
      ),
      ProvinceData(
        name = "Córdoba",
        center = GeoPointData(-31.4201, -64.1888),
        departments =
          listOf(
            DepartmentData("Capital", listOf("Centro", "Nueva Córdoba", "General Paz", "Alta Córdoba", "Cerro de las Rosas", "Argüello")),
            DepartmentData("Colón", listOf("Jesús María", "Villa Allende", "Unquillo", "Río Ceballos", "Mendiolaza")),
            DepartmentData("Punilla", listOf("Villa Carlos Paz", "Cosquín", "La Falda", "Capilla del Monte")),
            DepartmentData("Río Cuarto", listOf("Río Cuarto", "Las Higueras", "Holmberg")),
            DepartmentData("General San Martín", listOf("Villa María", "Villa Nueva")),
          ),
      ),
      ProvinceData(
        name = "Santa Fe",
        center = GeoPointData(-32.9468, -60.6393),
        departments =
          listOf(
            DepartmentData("Rosario", listOf("Rosario Centro", "Fisherton", "Echesortu", "Pichincha", "Funes", "Villa Gobernador Gálvez")),
            DepartmentData("La Capital", listOf("Santa Fe", "Santo Tomé", "Recreo", "Sauce Viejo")),
            DepartmentData("Castellanos", listOf("Rafaela", "Sunchales")),
            DepartmentData("General López", listOf("Venado Tuerto", "Firmat")),
          ),
      ),
      ProvinceData(
        name = "Mendoza",
        center = GeoPointData(-32.8895, -68.8458),
        departments =
          listOf(
            DepartmentData("Capital", listOf("Centro", "Quinta Sección", "Sexta Sección", "Parque General San Martín")),
            DepartmentData("Godoy Cruz", listOf("Godoy Cruz", "Benegas", "Las Tortugas")),
            DepartmentData("Guaymallén", listOf("Dorrego", "Villa Nueva", "San José")),
            DepartmentData("Luján de Cuyo", listOf("Luján de Cuyo", "Chacras de Coria", "Mayor Drummond")),
            DepartmentData("San Rafael", listOf("San Rafael", "Cuadro Nacional")),
          ),
      ),
      ProvinceData(
        name = "Tucumán",
        center = GeoPointData(-26.8083, -65.2176),
        departments =
          listOf(
            DepartmentData("Capital", listOf("San Miguel de Tucumán", "Barrio Norte", "Barrio Sur", "Villa Luján")),
            DepartmentData("Yerba Buena", listOf("Yerba Buena", "San José", "Marcos Paz")),
            DepartmentData("Tafí Viejo", listOf("Tafí Viejo", "Los Pocitos", "Lomas de Tafí")),
          ),
      ),
      ProvinceData(
        name = "Salta",
        center = GeoPointData(-24.7821, -65.4232),
        departments =
          listOf(
            DepartmentData("Capital", listOf("Salta Centro", "Tres Cerritos", "Grand Bourg", "San Lorenzo")),
            DepartmentData("Cerrillos", listOf("Cerrillos", "La Merced")),
            DepartmentData("Orán", listOf("San Ramón de la Nueva Orán")),
          ),
      ),
      ProvinceData(
        name = "Neuquén",
        center = GeoPointData(-38.9516, -68.0591),
        departments =
          listOf(
            DepartmentData("Confluencia", listOf("Neuquén", "Plottier", "Centenario", "Cutral Có")),
            DepartmentData("Lácar", listOf("San Martín de los Andes")),
            DepartmentData("Los Lagos", listOf("Villa La Angostura")),
          ),
      ),
      ProvinceData(
        name = "Río Negro",
        center = GeoPointData(-41.1335, -71.3103),
        departments =
          listOf(
            DepartmentData("Bariloche", listOf("San Carlos de Bariloche", "El Bolsón")),
            DepartmentData("General Roca", listOf("General Roca", "Cipolletti", "Villa Regina")),
            DepartmentData("Adolfo Alsina", listOf("Viedma")),
          ),
      ),
      ProvinceData(
        name = "Entre Ríos",
        center = GeoPointData(-31.7333, -60.5297),
        departments =
          listOf(
            DepartmentData("Paraná", listOf("Paraná", "Oro Verde", "Crespo")),
            DepartmentData("Concordia", listOf("Concordia")),
            DepartmentData("Gualeguaychú", listOf("Gualeguaychú")),
          ),
      ),
      ProvinceData(
        name = "Corrientes",
        center = GeoPointData(-27.4692, -58.8306),
        departments =
          listOf(
            DepartmentData("Capital", listOf("Corrientes")),
            DepartmentData("Goya", listOf("Goya")),
          ),
      ),
      ProvinceData(
        name = "Misiones",
        center = GeoPointData(-27.3671, -55.8961),
        departments =
          listOf(
            DepartmentData("Capital", listOf("Posadas", "Garupá")),
            DepartmentData("Iguazú", listOf("Puerto Iguazú")),
            DepartmentData("Oberá", listOf("Oberá")),
          ),
      ),
      ProvinceData(
        name = "Chaco",
        center = GeoPointData(-27.4514, -58.9867),
        departments =
          listOf(
            DepartmentData("San Fernando", listOf("Resistencia", "Barranqueras", "Fontana")),
          ),
      ),
      ProvinceData(
        name = "San Juan",
        center = GeoPointData(-31.5375, -68.5364),
        departments =
          listOf(
            DepartmentData("Capital", listOf("San Juan", "Concepción", "Desamparados")),
            DepartmentData("Rivadavia", listOf("Rivadavia")),
          ),
      ),
      ProvinceData(
        name = "Chubut",
        center = GeoPointData(-43.2489, -65.3051),
        departments =
          listOf(
            DepartmentData("Rawson", listOf("Trelew", "Rawson", "Playa Unión")),
            DepartmentData("Biedma", listOf("Puerto Madryn")),
            DepartmentData("Escalante", listOf("Comodoro Rivadavia")),
          ),
      ),
    )

  fun findProvinceCenter(provinceName: String): GeoPointData =
    provinces.firstOrNull { it.name.equals(provinceName, ignoreCase = true) }?.center ?: defaultCenter

  fun departmentsFor(provinceName: String): List<DepartmentData> =
    provinces.firstOrNull { it.name == provinceName }?.departments ?: emptyList()

  fun localitiesFor(provinceName: String, departmentName: String): List<String> =
    departmentsFor(provinceName).firstOrNull { it.name == departmentName }?.localities ?: emptyList()
}

fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
  val earthRadiusMeters = 6_371_000.0
  val dLat = Math.toRadians(lat2 - lat1)
  val dLon = Math.toRadians(lon2 - lon1)
  val a =
    sin(dLat / 2).pow(2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
  val c = 2 * atan2(sqrt(a), sqrt(1 - a))
  return earthRadiusMeters * c
}

fun formatDistanceLabel(meters: Double): String {
  return if (meters < 1000.0) {
    "${meters.toInt()} m"
  } else {
    val km = meters / 1000.0
    if (km < 10.0) String.format("%.1f km", km) else "${km.toInt()} km"
  }
}

fun formatRadiusLabel(meters: Int): String {
  return if (meters < 1000) "$meters m" else String.format("%.1f km", meters / 1000.0)
}
