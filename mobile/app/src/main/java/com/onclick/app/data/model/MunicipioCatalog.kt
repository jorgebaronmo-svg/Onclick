package com.onclick.app.data.model

data class MunicipioOption(
    val id: Int,
    val nombre: String,
    val departamento: String
) {
    val displayLabel: String
        get() = "$nombre, $departamento"
}

object MunicipioCatalog {
    val items: List<MunicipioOption> = listOf(
        MunicipioOption(id = 1065, nombre = "Cali", departamento = "Valle del Cauca"),
        MunicipioOption(id = 415, nombre = "Popayán", departamento = "Cauca"),
        MunicipioOption(id = 495, nombre = "Bogotá", departamento = "Cundinamarca"),
        MunicipioOption(id = 73, nombre = "Medellín", departamento = "Antioquia"),
        MunicipioOption(id = 868, nombre = "Armenia", departamento = "Quindío"),
        MunicipioOption(id = 136, nombre = "Barranquilla", departamento = "Atlántico"),
        MunicipioOption(id = 18, nombre = "Bello", departamento = "Antioquia"),
        MunicipioOption(id = 904, nombre = "Bucaramanga", departamento = "Santander"),
        MunicipioOption(id = 506, nombre = "Chía", departamento = "Cundinamarca"),
        MunicipioOption(id = 824, nombre = "Cúcuta", departamento = "Norte de Santander"),
        MunicipioOption(id = 50, nombre = "Envigado", departamento = "Antioquia"),
        MunicipioOption(id = 1030, nombre = "Ibagué", departamento = "Tolima"),
        MunicipioOption(id = 1077, nombre = "Jamundí", departamento = "Valle del Cauca"),
        MunicipioOption(id = 336, nombre = "Manizales", departamento = "Caldas"),
        MunicipioOption(id = 617, nombre = "Montería", departamento = "Córdoba"),
        MunicipioOption(id = 656, nombre = "Neiva", departamento = "Huila"),
        MunicipioOption(id = 1082, nombre = "Palmira", departamento = "Valle del Cauca"),
        MunicipioOption(id = 792, nombre = "Pasto", departamento = "Nariño"),
        MunicipioOption(id = 889, nombre = "Pereira", departamento = "Risaralda"),
        MunicipioOption(id = 717, nombre = "Santa Marta", departamento = "Magdalena"),
        MunicipioOption(id = 573, nombre = "Soacha", departamento = "Cundinamarca"),
        MunicipioOption(id = 749, nombre = "Villavicencio", departamento = "Meta"),
        MunicipioOption(id = 1096, nombre = "Yumbo", departamento = "Valle del Cauca")
    )
}
