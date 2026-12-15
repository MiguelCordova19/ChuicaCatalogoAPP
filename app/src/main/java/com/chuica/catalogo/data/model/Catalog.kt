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
    val price: Double,
    val categoryId: String,
    val typeId: String,
    val brandId: String,
    val inStock: Boolean = true,
    val badge: ProductBadge? = null,
)

data class CatalogBanner(
    val id: String,
    val tag: String,
    val title: String,
    val subtitle: String,
    val startColor: Long,
    val endColor: Long,
)

enum class ProductSort(val label: String) {
    RECOMMENDED("Recomendados"),
    NAME("Nombre A-Z"),
    PRICE_LOW("Menor precio"),
    PRICE_HIGH("Mayor precio"),
    BRAND("Marca A-Z"),
}

data class ProductFilter(
    val query: String = "",
    val categoryId: String? = null,
    val typeId: String? = null,
    val brandId: String? = null,
    val onlyFavorites: Boolean = false,
    val sort: ProductSort = ProductSort.RECOMMENDED,
)
