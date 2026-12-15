package com.chuica.catalogo.data.sample

import com.chuica.catalogo.data.model.Brand
import com.chuica.catalogo.data.model.CandyType
import com.chuica.catalogo.data.model.CatalogBanner
import com.chuica.catalogo.data.model.Category
import com.chuica.catalogo.data.model.Product
import com.chuica.catalogo.data.model.ProductBadge

/**
 * Datos de demostración para validar el diseño antes de conectar Supabase.
 * Se reemplazarán por el catálogo sincronizado (Room + sync delta).
 * Precios en soles peruanos (S/).
 */
object SampleCatalog {

    val banners: List<CatalogBanner> = listOf(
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

    val categories: List<Category> = listOf(
        Category("c-chocolates", "Chocolates", 0xFFFFE9DD, 0xFFF36B2E),
        Category("c-gomitas", "Gomitas", 0xFFE1F4F3, 0xFF253C96),
        Category("c-paletas", "Paletas", 0xFFFFF1D6, 0xFFF59A1E),
        Category("c-caramelos", "Caramelos", 0xFFE3E7F8, 0xFF253C96),
        Category("c-chicles", "Chicles", 0xFFE4F6F4, 0xFF177E75),
        Category("c-galletas", "Galletas", 0xFFF9EBE1, 0xFFC25A2B),
        Category("c-tipicos", "Dulces típicos", 0xFFFBE7EF, 0xFFC2416B),
        Category("c-malvaviscos", "Malvaviscos", 0xFFEFEAF9, 0xFF6B4EAB),
    )

    val types: List<CandyType> = listOf(
        CandyType("t-choco-leche", "Chocolate de leche", "c-chocolates"),
        CandyType("t-choco-oscuro", "Chocolate oscuro", "c-chocolates"),
        CandyType("t-choco-relleno", "Chocolate relleno", "c-chocolates"),
        CandyType("t-gomita-grenetina", "Gomita de grenetina", "c-gomitas"),
        CandyType("t-gomita-acida", "Gomita ácida", "c-gomitas"),
        CandyType("t-gomita-enchilada", "Gomita enchilada", "c-gomitas"),
        CandyType("t-paleta-car", "Paleta de caramelo", "c-paletas"),
        CandyType("t-paleta-dura", "Paleta dura", "c-paletas"),
        CandyType("t-car-macizo", "Caramelo macizo", "c-caramelos"),
        CandyType("t-car-masticable", "Caramelo masticable", "c-caramelos"),
        CandyType("t-chicle", "Chicle", "c-chicles"),
        CandyType("t-galleta-rellena", "Galleta rellena", "c-galletas"),
        CandyType("t-tipico", "Dulce típico", "c-tipicos"),
        CandyType("t-malvavisco", "Malvavisco", "c-malvaviscos"),
    )

    val brands: List<Brand> = listOf(
        Brand("b-mars", "Mars Wrigley", "M", 0xFF1B3A93),
        Brand("b-hersheys", "Hershey's", "H", 0xFF6B3FA0),
        Brand("b-ferrero", "Ferrero", "F", 0xFFB08D57),
        Brand("b-mondelez", "Mondelez", "MD", 0xFF7A4EAB),
        Brand("b-vero", "Dulces Vero", "V", 0xFFE23B3B),
        Brand("b-delarosa", "De la Rosa", "DR", 0xFFD99A2B),
        Brand("b-sonrics", "Sonric's", "S", 0xFF2E7D4F),
        Brand("b-jovy", "Jovy", "J", 0xFFF04E6E),
        Brand("b-bimbo", "Bimbo", "B", 0xFF0F4C9C),
        Brand("b-pelon", "Pelón Pelo Rico", "PP", 0xFFD4571F),
        Brand("b-lorena", "Dulces Lorena", "DL", 0xFFC2416B),
    )

    val products: List<Product> = listOf(
        // Chocolates
        Product(
            "p01", "Carlos V", "Chocolate de leche con leche entera y avellanas. El clásico de la barra mexicana.",
            4.50, "c-chocolates", "t-choco-leche", "b-mars", true, ProductBadge.POPULAR
        ),
        Product(
            "p02", "Snickers", "Barra de chocolate con caramelo, cacahuates y nougat.",
            5.50, "c-chocolates", "t-choco-relleno", "b-mars", true, ProductBadge.POPULAR
        ),
        Product(
            "p03", "Milky Way", "Chocolate de leche con suave relleno de nougat y caramelo.",
            4.50, "c-chocolates", "t-choco-relleno", "b-mars"
        ),
        Product(
            "p04", "M&M's Chocolate", "Lentejas de chocolate con cubierta de azúcar de colores.",
            6.00, "c-chocolates", "t-choco-leche", "b-mars", true, ProductBadge.POPULAR
        ),
        Product(
            "p05", "Kisses de Hershey's", "Bocados de chocolate de leche envueltos individualmente.",
            8.50, "c-chocolates", "t-choco-leche", "b-hersheys"
        ),
        Product(
            "p06", "Hershey's Cookies 'n' Creme", "Chocolate blanco con trozos de galleta de chocolate.",
            9.00, "c-chocolates", "t-choco-oscuro", "b-hersheys", true, ProductBadge.NEW
        ),
        Product(
            "p07", "Ferrero Rocher", "Esfera de chocolate con avellana entera y crujiente de oblea.",
            12.00, "c-chocolates", "t-choco-relleno", "b-ferrero", true, ProductBadge.POPULAR
        ),
        Product(
            "p08", "Kinder Sorpresa", "Huevo de chocolate con leche y sorpresa en su interior.",
            14.00, "c-chocolates", "t-choco-leche", "b-ferrero", false
        ),

        // Gomitas
        Product(
            "p09", "Vero Mango", "Gomita de mango con chile en polvo. Dulce y picosito a la vez.",
            2.00, "c-gomitas", "t-gomita-enchilada", "b-vero", true, ProductBadge.POPULAR
        ),
        Product(
            "p10", "Vero Rebanaditas", "Rodajas de gomita de sandía y fresa con chile.",
            2.00, "c-gomitas", "t-gomita-enchilada", "b-vero"
        ),
        Product(
            "p11", "Salsagheti Sandía", "Tiras de gomita ácida con salsa de tamarindo.",
            2.50, "c-gomitas", "t-gomita-acida", "b-vero", true, ProductBadge.NEW
        ),
        Product(
            "p12", "Gomitas Tutsi", "Surtido de gomitas de frutas en presentación individual.",
            3.00, "c-gomitas", "t-gomita-grenetina", "b-jovy"
        ),
        Product(
            "p13", "Gomichelas", "Gomitas ácidas con polvo de chile y limón.",
            2.50, "c-gomitas", "t-gomita-acida", "b-sonrics", false
        ),

        // Paletas
        Product(
            "p14", "Paleta Payaso", "Paleta cubierta de malvavisco con cara de payaso.",
            2.50, "c-paletas", "t-malvavisco", "b-vero", true, ProductBadge.POPULAR
        ),
        Product(
            "p15", "Paleta Tutsi", "Paleta dura de frutas con centro suave.",
            1.50, "c-paletas", "t-paleta-dura", "b-jovy"
        ),
        Product(
            "p16", "Rockaleta", "Paleta dura con polvo ácido dentro del palito.",
            1.50, "c-paletas", "t-paleta-dura", "b-sonrics"
        ),
        Product(
            "p17", "Paleta de Caramelo De la Rosa", "Paleta de caramelo macizo sabor fresa.",
            1.00, "c-paletas", "t-paleta-car", "b-delarosa"
        ),

        // Caramelos
        Product(
            "p18", "Skittles", "Caramelos macizos de frutas con cubierta crujiente.",
            3.50, "c-caramelos", "t-car-macizo", "b-mars"
        ),
        Product(
            "p19", "Starburst", "Caramelos masticables de jugo de fruta.",
            3.00, "c-caramelos", "t-car-masticable", "b-mars"
        ),
        Product(
            "p20", "Halls Menta", "Caramelo macizo mentolado para el aliento.",
            2.00, "c-caramelos", "t-car-macizo", "b-mondelez"
        ),
        Product(
            "p21", "Bubbaloo Fresa", "Caramelo masticable con centro líquido de fresa.",
            1.00, "c-caramelos", "t-car-masticable", "b-mondelez", false
        ),

        // Chicles
        Product(
            "p22", "Trident Menta", "Chicle sin azúcar con sabor a menta fresca.",
            2.50, "c-chicles", "t-chicle", "b-mondelez"
        ),
        Product(
            "p23", "Trident Sandía", "Chicle sin azúcar con sabor a sandía.",
            2.50, "c-chicles", "t-chicle", "b-mondelez", true, ProductBadge.NEW
        ),

        // Galletas
        Product(
            "p24", "Gansito", "Pastelito de chocolate relleno de mermelada y crema.",
            3.00, "c-galletas", "t-galleta-rellena", "b-bimbo", true, ProductBadge.POPULAR
        ),
        Product(
            "p25", "Barritas de Fresa", "Galleta rellena de mermelada de fresa.",
            2.00, "c-galletas", "t-galleta-rellena", "b-bimbo"
        ),
        Product(
            "p26", "Chocoroles", "Rol de chocolate relleno de crema sabor vainilla.",
            2.50, "c-galletas", "t-galleta-rellena", "b-bimbo"
        ),

        // Dulces típicos
        Product(
            "p27", "Mazapán De la Rosa", "Mazapán de cacahuate, el clásico mexicano.",
            2.00, "c-tipicos", "t-tipico", "b-delarosa", true, ProductBadge.POPULAR
        ),
        Product(
            "p28", "Pulparindo", "Tamarindo con chile y sal en barra.",
            1.50, "c-tipicos", "t-tipico", "b-delarosa"
        ),
        Product(
            "p29", "Pelón Pelo Rico", "Dulce de tamarindo en pasta con textura divertida.",
            2.00, "c-tipicos", "t-tipico", "b-pelon"
        ),
        Product(
            "p30", "Cocada Lorena", "Cocada artesanal de coco rallado.",
            1.50, "c-tipicos", "t-tipico", "b-lorena", false
        ),

        // Malvaviscos
        Product(
            "p31", "Malvaviscos Vero", "Malvaviscos suaves sabor fresa en bolsa.",
            3.00, "c-malvaviscos", "t-malvavisco", "b-vero"
        ),
        Product(
            "p32", "Nube de Fresa", "Esponja de malvavisco con cobertura de fresa.",
            2.50, "c-malvaviscos", "t-malvavisco", "b-lorena", true, ProductBadge.NEW
        ),
    )

    private val categoriesById = categories.associateBy { it.id }
    private val typesById = types.associateBy { it.id }
    private val brandsById = brands.associateBy { it.id }

    fun category(id: String?): Category? = id?.let { categoriesById[it] }
    fun type(id: String?): CandyType? = id?.let { typesById[it] }
    fun brand(id: String?): Brand? = id?.let { brandsById[it] }
    fun product(id: String): Product? = products.firstOrNull { it.id == id }

    fun productCount(categoryId: String): Int = products.count { it.categoryId == categoryId }
    fun productCountByType(typeId: String): Int = products.count { it.typeId == typeId }
    fun productCountByBrand(brandId: String): Int = products.count { it.brandId == brandId }

    fun typesOf(categoryId: String): List<CandyType> = types.filter { it.categoryId == categoryId }

    fun filter(
        query: String = "",
        categoryId: String? = null,
        typeId: String? = null,
        brandId: String? = null,
        onlyIds: Set<String>? = null,
    ): List<Product> {
        val q = query.trim().lowercase()
        return products.filter { product ->
            val matchesQuery = q.isEmpty() ||
                product.name.lowercase().contains(q) ||
                (brand(product.brandId)?.name?.lowercase()?.contains(q) == true) ||
                product.description.lowercase().contains(q)
            matchesQuery &&
                (categoryId == null || product.categoryId == categoryId) &&
                (typeId == null || product.typeId == typeId) &&
                (brandId == null || product.brandId == brandId) &&
                (onlyIds == null || product.id in onlyIds)
        }
    }
}
