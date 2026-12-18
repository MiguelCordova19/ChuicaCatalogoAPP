package com.chuica.catalogo.data.model

/**
 * Banners decorativos del inicio. Por ahora son fijos; cuando se agregue la
 * tabla `banners` en Supabase se cargarán igual que el resto del catálogo.
 */
val defaultBanners: List<CatalogBanner> = listOf(
    CatalogBanner(
        id = "b-novedades",
        tag = "NUEVO",
        title = "Nuevos sabores",
        subtitle = "Descubre la colección de temporada",
        startColor = 0xFFF36B2E,
        endColor = 0xFFF59A1E,
    ),
    CatalogBanner(
        id = "b-tipicos",
        tag = "CLÁSICOS",
        title = "Dulces típicos",
        subtitle = "Los mexicanos de siempre, en un solo lugar",
        startColor = 0xFF19244E,
        endColor = 0xFF253C96,
    ),
    CatalogBanner(
        id = "b-gomitas",
        tag = "POPULARES",
        title = "Gomitas y ácidos",
        subtitle = "Las favoritas de la tienda",
        startColor = 0xFF253C96,
        endColor = 0xFF177E75,
    ),
)
