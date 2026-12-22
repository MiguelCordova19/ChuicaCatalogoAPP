package com.chuica.catalogo.data.model

data class Category(
    val id: String,
    val name: String,
    val softColor: Long,
    val accentColor: Long,
)

data class CandyType(
    val id: String,
    val name: String,
    val categoryId: String,
)

data class Brand(
    val id: String,
    val name: String,
    val initials: String,
    val color: Long,
    val logoUrl: String? = null,
)

enum class ProductBadge(val label: String) {
    NEW("Nuevo"),
    POPULAR("Popular"),
    SEASONAL("Temporada"),
}

data class Product(
    val id: String,
    val name: String,
    val description: String,
    /** Precio horizontal (venta al público). */
    val price: Double,
    val categoryId: String,
    val typeId: String,
    val brandId: String,
    /** Precio mayorista opcional; solo se muestra si el usuario lo solicita. */
    val wholesalePrice: Double? = null,
    val inStock: Boolean = true,
    val badge: ProductBadge? = null,
    /** Fotos del dulce en orden. La primera es la portada de las tarjetas. */
    val imageUrls: List<String> = emptyList(),
    /** Orden definido en el dashboard (se conserva por compatibilidad; el catálogo se ordena por nombre). */
    val sortOrder: Int = 0,
) {
    val coverImageUrl: String? get() = imageUrls.firstOrNull()
}

data class CatalogBanner(
    val id: String,
    val tag: String,
    val title: String,
    val subtitle: String,
    val startColor: Long,
    val endColor: Long,
    /** "text" (etiqueta, título y subtítulo) o "image" (solo imagen). */
    val bannerType: String = "text",
    val imageUrl: String? = null,
) {
    val isImage: Boolean get() = bannerType == "image" && !imageUrl.isNullOrBlank()
}

enum class ProductSort(val label: String) {
    /** Orden predeterminado: por nombre A-Z. */
    RECOMMENDED("Nombre A-Z"),

    /** Alias heredado de A-Z (se conserva para filtros guardados). */
    NAME("Nombre A-Z"),
    PRICE_LOW("Menor precio"),
    PRICE_HIGH("Mayor precio"),
    BRAND("Marca A-Z");

    companion object {
        /** Opciones que se muestran en el menú de orden. */
        val menuEntries: List<ProductSort> = listOf(RECOMMENDED, PRICE_LOW, PRICE_HIGH, BRAND)
    }
}

data class ProductFilter(
    val query: String = "",
    val categoryId: String? = null,
    val typeId: String? = null,
    val brandId: String? = null,
    val onlyFavorites: Boolean = false,
    val sort: ProductSort = ProductSort.RECOMMENDED,
    /** Si no es null, limita los resultados a estos IDs (se usa para favoritos). */
    val onlyIds: Set<String>? = null,
)
